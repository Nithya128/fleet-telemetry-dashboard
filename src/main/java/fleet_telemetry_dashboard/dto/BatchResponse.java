package fleet_telemetry_dashboard.dto;

import java.util.List;

/** Counts for one batch. errors holds the first few rejection reasons. */
public record BatchResponse(int received, int stored, int duplicates, int rejected, List<String> errors) {
}
