package fleet_telemetry_dashboard.service;

import fleet_telemetry_dashboard.dto.BatchResponse;
import fleet_telemetry_dashboard.dto.TelemetryRequest;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BatchIngestionService {

    public static final int MAX_BATCH = 500;

    private final TelemetryService telemetryService;
    private final Validator validator;

    public BatchResponse ingestBatch(List<TelemetryRequest> readings) {
        if (readings.isEmpty() || readings.size() > MAX_BATCH) {
            throw new BadRequestException("Batch must contain between 1 and " + MAX_BATCH + " readings");
        }
        int stored = 0, duplicates = 0, rejected = 0;
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < readings.size(); i++) {
            TelemetryRequest r = readings.get(i);
            List<String> problems = validate(r);
            if (!problems.isEmpty()) {
                rejected++;
                if (errors.size() < 10) {
                    errors.add("index " + i + ": " + String.join("; ", problems));
                }
            } else if (telemetryService.ingest(r) == IngestOutcome.STORED) {
                stored++;
            } else {
                duplicates++;
            }
        }
        return new BatchResponse(readings.size(), stored, duplicates, rejected, errors);
    }

    private List<String> validate(TelemetryRequest r) {
        if (r == null) {
            return List.of("reading is null");
        }
        return validator.validate(r).stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .sorted().toList();
    }
}
