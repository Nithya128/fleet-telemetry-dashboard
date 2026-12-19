package fleet_telemetry_dashboard.dto;

import java.time.Instant;
import java.util.List;

/** The standard shape of every error response. */
public record ApiError(Instant timestamp, int status, String error, List<String> details) {
}
