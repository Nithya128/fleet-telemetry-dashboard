package fleet_telemetry_dashboard.repository;

import fleet_telemetry_dashboard.model.TelemetryEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TelemetryEventRepository extends JpaRepository<TelemetryEvent, Long> {

    List<TelemetryEvent> findByVehicleIdOrderByTsAsc(String vehicleId);

    Optional<TelemetryEvent> findFirstByVehicleIdOrderByTsDesc(String vehicleId);

    boolean existsByVehicleIdAndTs(String vehicleId, LocalDateTime ts);
}
