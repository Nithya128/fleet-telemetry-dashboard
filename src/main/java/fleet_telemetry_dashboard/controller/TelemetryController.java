package fleet_telemetry_dashboard.controller;

import fleet_telemetry_dashboard.dto.IngestionResponse;
import fleet_telemetry_dashboard.dto.TelemetryRequest;
import fleet_telemetry_dashboard.service.IngestOutcome;
import fleet_telemetry_dashboard.service.TelemetryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/telemetry")
@RequiredArgsConstructor
public class TelemetryController {

    private final TelemetryService telemetryService;

    @PostMapping
    public ResponseEntity<IngestionResponse> ingest(@Valid @RequestBody TelemetryRequest request) {
        IngestOutcome outcome = telemetryService.ingest(request);
        HttpStatus status = (outcome == IngestOutcome.STORED) ? HttpStatus.CREATED : HttpStatus.OK;
        IngestionResponse body = new IngestionResponse(outcome.name(), request.vehicleId(), request.timestamp());
        return ResponseEntity.status(status).body(body);
    }
}
