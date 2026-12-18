package fleet_telemetry_dashboard.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "alerts")
@Getter
@Setter
@NoArgsConstructor
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "vehicle_id", nullable = false, length = 36)
    private String vehicleId;

    @Column(nullable = false)
    private LocalDateTime ts;

    /** For example OVERSPEED, HARSH_BRAKING, LOW_FUEL. */
    @Column(nullable = false, length = 30)
    private String type;

    /** For example INFO, WARNING, CRITICAL. */
    @Column(nullable = false, length = 10)
    private String severity;

    @Column(nullable = false, length = 255)
    private String message;
}
