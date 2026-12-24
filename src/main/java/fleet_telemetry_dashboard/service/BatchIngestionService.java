package fleet_telemetry_dashboard.service;

import fleet_telemetry_dashboard.dto.BatchResponse;
import fleet_telemetry_dashboard.dto.TelemetryRequest;
import fleet_telemetry_dashboard.repository.TelemetryEventRepository;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BatchIngestionService {

    public static final int MAX_BATCH = 500;

    private static final String INSERT_EVENT = """
            INSERT IGNORE INTO telemetry_events
              (vehicle_id, ts, lat, lon, speed_kmh, fuel_pct, engine_temp_c, rpm, ignition)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""";

    private final TelemetryEventRepository telemetryEventRepository;
    private final JdbcTemplate jdbc;
    private final Validator validator;
    private final TripService tripService;

    @Transactional
    public BatchResponse ingestBatch(List<TelemetryRequest> readings) {
        if (readings.isEmpty() || readings.size() > MAX_BATCH) {
            throw new BadRequestException("Batch must contain between 1 and " + MAX_BATCH + " readings");
        }
        List<String> errors = new ArrayList<>();
        int rejected = 0;
        int duplicates = 0;

        // 1. Keep valid readings; drop repeats inside the batch itself.
        Map<String, TelemetryRequest> unique = new LinkedHashMap<>();
        for (int i = 0; i < readings.size(); i++) {
            TelemetryRequest r = readings.get(i);
            List<String> problems = validate(r);
            if (!problems.isEmpty()) {
                rejected++;
                if (errors.size() < 10) {
                    errors.add("index " + i + ": " + String.join("; ", problems));
                }
            } else if (unique.putIfAbsent(r.vehicleId() + "|" + toUtc(r), r) != null) {
                duplicates++;
            }
        }

        // 2. Drop readings that are already stored (one query per vehicle).
        Map<String, List<TelemetryRequest>> byVehicle = unique.values().stream()
                .collect(Collectors.groupingBy(TelemetryRequest::vehicleId));
        List<TelemetryRequest> fresh = new ArrayList<>();
        for (Map.Entry<String, List<TelemetryRequest>> entry : byVehicle.entrySet()) {
            List<LocalDateTime> times = entry.getValue().stream().map(this::toUtc).toList();
            Set<LocalDateTime> existing = new HashSet<>(telemetryEventRepository.findTimestamps(
                    entry.getKey(), Collections.min(times), Collections.max(times)));
            for (TelemetryRequest r : entry.getValue()) {
                if (existing.contains(toUtc(r))) {
                    duplicates++;
                } else {
                    fresh.add(r);
                }
            }
        }

        // 3. Insert in time order, even if the batch arrived out of order.
        fresh.sort(Comparator.comparing(TelemetryRequest::vehicleId).thenComparing(TelemetryRequest::timestamp));
        if (!fresh.isEmpty()) {
            jdbc.batchUpdate("INSERT IGNORE INTO vehicles (id, name) VALUES (?, ?)",
                    fresh.stream().map(TelemetryRequest::vehicleId).distinct()
                            .map(id -> new Object[]{id, id}).toList());
            jdbc.batchUpdate(INSERT_EVENT, fresh.stream().map(r -> new Object[]{
                    r.vehicleId(), toUtc(r), r.lat(), r.lon(), r.speedKmh(), r.fuelPct(),
                    r.engineTempC(), r.rpm(), r.ignition()}).toList());
        }
        fresh.stream().map(TelemetryRequest::vehicleId).distinct().forEach(tripService::detectTrips);
        return new BatchResponse(readings.size(), fresh.size(), duplicates, rejected, errors);
    }

    private LocalDateTime toUtc(TelemetryRequest r) {
        return LocalDateTime.ofInstant(r.timestamp().truncatedTo(ChronoUnit.MILLIS), ZoneOffset.UTC);
    }

    private List<String> validate(TelemetryRequest r) {
        if (r == null) {
            return List.of("reading is null");
        }
        return validator.validate(r).stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .sorted().toList();
    }
}
