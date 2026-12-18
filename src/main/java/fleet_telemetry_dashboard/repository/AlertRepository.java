package fleet_telemetry_dashboard.repository;

import fleet_telemetry_dashboard.model.Alert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findTop50ByOrderByTsDesc();
}
