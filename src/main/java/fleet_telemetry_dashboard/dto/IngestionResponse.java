package fleet_telemetry_dashboard.dto;

import java.time.Instant;

/** What the API returns after a reading is processed. status is STORED or DUPLICATE. */
public record IngestionResponse(String status, String vehicleId, Instant timestamp) {
}
