package fleet_telemetry_dashboard.repository;

import fleet_telemetry_dashboard.model.Trip;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TripRepository extends JpaRepository<Trip, Long> {

    List<Trip> findByVehicleIdOrderByStartTsDesc(String vehicleId);
}
