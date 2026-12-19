package fleet_telemetry_dashboard.service;

import fleet_telemetry_dashboard.dto.TelemetryRequest;
import fleet_telemetry_dashboard.model.TelemetryEvent;
import fleet_telemetry_dashboard.model.Vehicle;
import fleet_telemetry_dashboard.repository.TelemetryEventRepository;
import fleet_telemetry_dashboard.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class TelemetryService {

    private final VehicleRepository vehicleRepository;
    private final TelemetryEventRepository telemetryEventRepository;

    public IngestOutcome ingest(TelemetryRequest request) {
        // The column stores milliseconds, so trim finer precision to compare like with like.
        LocalDateTime ts = LocalDateTime.ofInstant(
                request.timestamp().truncatedTo(ChronoUnit.MILLIS), ZoneOffset.UTC);

        if (telemetryEventRepository.existsByVehicleIdAndTs(request.vehicleId(), ts)) {
            return IngestOutcome.DUPLICATE;
        }

        ensureVehicleExists(request.vehicleId());

        try {
            telemetryEventRepository.saveAndFlush(toEntity(request, ts));
            return IngestOutcome.STORED;
        } catch (DataIntegrityViolationException e) {
            // A second request stored the same reading between our check and our insert.
            return IngestOutcome.DUPLICATE;
        }
    }

    private void ensureVehicleExists(String vehicleId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            try {
                vehicleRepository.saveAndFlush(new Vehicle(vehicleId, vehicleId));
            } catch (DataIntegrityViolationException e) {
                // Another request created this vehicle at the same moment; that's fine.
            }
        }
    }

    private TelemetryEvent toEntity(TelemetryRequest request, LocalDateTime ts) {
        TelemetryEvent event = new TelemetryEvent();
        event.setVehicleId(request.vehicleId());
        event.setTs(ts);
        event.setLat(request.lat());
        event.setLon(request.lon());
        event.setSpeedKmh(request.speedKmh());
        event.setFuelPct(request.fuelPct());
        event.setEngineTempC(request.engineTempC());
        event.setRpm(request.rpm());
        event.setIgnition(request.ignition());
        return event;
    }
}
