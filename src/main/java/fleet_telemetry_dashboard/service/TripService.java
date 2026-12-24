package fleet_telemetry_dashboard.service;

import fleet_telemetry_dashboard.engine.TripDetector;
import fleet_telemetry_dashboard.model.TelemetryEvent;
import fleet_telemetry_dashboard.model.Trip;
import fleet_telemetry_dashboard.repository.TelemetryEventRepository;
import fleet_telemetry_dashboard.repository.TripRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TripService {

    private static final LocalDateTime EPOCH = LocalDateTime.of(1970, 1, 1, 0, 0);

    private final TelemetryEventRepository telemetryEventRepository;
    private final TripRepository tripRepository;
    private final TripDetector tripDetector = new TripDetector();

    /** Finds new finished trips for one vehicle and saves them. Returns how many were saved. */
    @Transactional
    public int detectTrips(String vehicleId) {
        LocalDateTime after = tripRepository.findFirstByVehicleIdOrderByEndTsDesc(vehicleId)
                .map(Trip::getEndTs)
                .orElse(EPOCH);
        List<TelemetryEvent> readings =
                telemetryEventRepository.findByVehicleIdAndTsAfterOrderByTsAsc(vehicleId, after);

        int saved = 0;
        for (Trip trip : tripDetector.detect(readings)) {
            if (!tripRepository.existsByVehicleIdAndStartTs(vehicleId, trip.getStartTs())) {
                tripRepository.save(trip);
                saved++;
            }
        }
        return saved;
    }
}
