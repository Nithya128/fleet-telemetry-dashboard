package fleet_telemetry_dashboard.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * One telemetry reading sent by a vehicle (or the simulator).
 * Wrapper types (Double, Integer, Boolean) are used on purpose so that a
 * missing field is null and can be reported, instead of silently becoming 0.
 */
public record TelemetryRequest(

        @NotBlank(message = "is required")
        @Size(max = 36, message = "must be at most 36 characters")
        String vehicleId,

        @NotNull(message = "is required")
        Instant timestamp,

        @NotNull(message = "is required")
        @DecimalMin(value = "-90.0", message = "must be between -90 and 90")
        @DecimalMax(value = "90.0", message = "must be between -90 and 90")
        Double lat,

        @NotNull(message = "is required")
        @DecimalMin(value = "-180.0", message = "must be between -180 and 180")
        @DecimalMax(value = "180.0", message = "must be between -180 and 180")
        Double lon,

        @NotNull(message = "is required")
        @DecimalMin(value = "0.0", message = "must be between 0 and 250")
        @DecimalMax(value = "250.0", message = "must be between 0 and 250")
        Double speedKmh,

        @NotNull(message = "is required")
        @DecimalMin(value = "0.0", message = "must be between 0 and 100")
        @DecimalMax(value = "100.0", message = "must be between 0 and 100")
        Double fuelPct,

        @NotNull(message = "is required")
        @DecimalMin(value = "-40.0", message = "must be between -40 and 150")
        @DecimalMax(value = "150.0", message = "must be between -40 and 150")
        Double engineTempC,

        @NotNull(message = "is required")
        @Min(value = 0, message = "must be between 0 and 10000")
        @Max(value = 10000, message = "must be between 0 and 10000")
        Integer rpm,

        @NotNull(message = "is required")
        Boolean ignition
) {
}
