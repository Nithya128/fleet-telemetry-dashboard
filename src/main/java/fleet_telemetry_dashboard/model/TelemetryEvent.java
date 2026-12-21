package fleet_telemetry_dashboard.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "telemetry_events",
    uniqueConstraints = @UniqueConstraint(name = "uq_vehicle_ts", columnNames = {"vehicle_id", "ts"})
)
@Getter
@Setter
@NoArgsConstructor
public class TelemetryEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vehicle_id", nullable = false, length = 36)
    private String vehicleId;

    /** Reading time, always in UTC. */
    @Column(nullable = false)
    private LocalDateTime ts;

    @Column(nullable = false)
    private double lat;

    @Column(nullable = false)
    private double lon;

    @Column(name = "speed_kmh", nullable = false)
    private double speedKmh;

    @Column(name = "fuel_pct", nullable = false)
    private double fuelPct;

    @Column(name = "engine_temp_c", nullable = false)
    private double engineTempC;

    @Column(nullable = false)
    private int rpm;

    @Column(nullable = false)
    private boolean ignition;

    @Query("select e.ts from TelemetryEvent e where e.vehicleId = :vehicleId and e.ts between :from and :to")
    List<LocalDateTime> findTimestamps(@Param("vehicleId") String vehicleId,
                                       @Param("from") LocalDateTime from,
                                       @Param("to") LocalDateTime to);
}
