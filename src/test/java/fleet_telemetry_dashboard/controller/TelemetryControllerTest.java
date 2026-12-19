package fleet_telemetry_dashboard.controller;

import fleet_telemetry_dashboard.dto.TelemetryRequest;
import fleet_telemetry_dashboard.service.IngestOutcome;
import fleet_telemetry_dashboard.service.TelemetryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TelemetryController.class)
class TelemetryControllerTest {

    private static final String VALID_JSON = """
            {
              "vehicleId": "VEH-001",
              "timestamp": "2026-12-18T10:00:00Z",
              "lat": 12.9716,
              "lon": 77.5946,
              "speedKmh": 62.5,
              "fuelPct": 75.5,
              "engineTempC": 90.0,
              "rpm": 2200,
              "ignition": true
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TelemetryService telemetryService;

    @Test
    void validReadingIsStoredAndReturns201() throws Exception {
        when(telemetryService.ingest(any(TelemetryRequest.class))).thenReturn(IngestOutcome.STORED);

        mockMvc.perform(post("/api/telemetry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("STORED"))
                .andExpect(jsonPath("$.vehicleId").value("VEH-001"));
    }

    @Test
    void invalidSpeedReturns400WithClearMessage() throws Exception {
        String badSpeed = VALID_JSON.replace("\"speedKmh\": 62.5", "\"speedKmh\": -5");

        mockMvc.perform(post("/api/telemetry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badSpeed))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.details[0]").value("speedKmh: must be between 0 and 250"));
    }

    @Test
    void missingFieldReturns400() throws Exception {
        String noFuel = VALID_JSON.replace("\"fuelPct\": 75.5,", "");

        mockMvc.perform(post("/api/telemetry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(noFuel))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.length()").value(1))
                .andExpect(jsonPath("$.details[0]").value("fuelPct: is required"));
    }

    @Test
    void duplicateReadingReturns200() throws Exception {
        when(telemetryService.ingest(any(TelemetryRequest.class))).thenReturn(IngestOutcome.DUPLICATE);

        mockMvc.perform(post("/api/telemetry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DUPLICATE"));
    }
}
