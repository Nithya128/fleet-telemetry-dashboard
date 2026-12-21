package fleet_telemetry_dashboard.controller;

import fleet_telemetry_dashboard.dto.BatchResponse;
import fleet_telemetry_dashboard.dto.TelemetryRequest;
import fleet_telemetry_dashboard.service.BatchIngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/telemetry")
@RequiredArgsConstructor
public class BatchController {

    private final BatchIngestionService batchIngestionService;

    @PostMapping("/batch")
    public BatchResponse ingestBatch(@RequestBody List<TelemetryRequest> readings) {
        return batchIngestionService.ingestBatch(readings);
    }
}
