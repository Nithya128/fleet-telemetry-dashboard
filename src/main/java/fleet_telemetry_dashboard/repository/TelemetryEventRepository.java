package fleet_telemetry_dashboard.repository;

import fleet_telemetry_dashboard.model.TelemetryEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TelemetryEventRepository extends JpaRepository<TelemetryEvent, Long> {

    List<TelemetryEvent> findByVehicleIdOrderByTsAsc(String vehicleId);

    List<TelemetryEvent> findByVehicleIdAndTsAfterOrderByTsAsc(String vehicleId, LocalDateTime after);

    Optional<TelemetryEvent> findFirstByVehicleIdOrderByTsDesc(String vehicleId);

    boolean existsByVehicleIdAndTs(String vehicleId, LocalDateTime ts);

    @Query("select e.ts from TelemetryEvent e where e.vehicleId = :vehicleId and e.ts between :from and :to")
    List<LocalDateTime> findTimestamps(@Param("vehicleId") String vehicleId,
                                       @Param("from") LocalDateTime from,
                                       @Param("to") LocalDateTime to);
}
