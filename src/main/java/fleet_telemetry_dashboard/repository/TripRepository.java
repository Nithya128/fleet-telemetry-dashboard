package fleet_telemetry_dashboard.repository;

import fleet_telemetry_dashboard.model.Trip;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TripRepository extends JpaRepository<Trip, Long> {

    List<Trip> findByVehicleIdOrderByStartTsDesc(String vehicleId);

    Optional<Trip> findFirstByVehicleIdOrderByEndTsDesc(String vehicleId);

    boolean existsByVehicleIdAndStartTs(String vehicleId, LocalDateTime startTs);
}
