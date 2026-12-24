package fleet_telemetry_dashboard.service;

import fleet_telemetry_dashboard.dto.BatchResponse;
import fleet_telemetry_dashboard.dto.TelemetryRequest;
import fleet_telemetry_dashboard.repository.TelemetryEventRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BatchIngestionServiceTest {

    private final TelemetryEventRepository repository = mock(TelemetryEventRepository.class);
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final TripService tripService = mock(TripService.class);
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final BatchIngestionService service = new BatchIngestionService(repository, jdbc, validator, tripService);

    private TelemetryRequest reading(String time, double speed) {
        return new TelemetryRequest("VEH-001", Instant.parse("2026-12-18T" + time + "Z"),
                12.97, 77.59, speed, 70.0, 90.0, 2000, true);
    }

    @Test
    void invalidReadingIsRejectedWithoutBlockingTheRest() {
        BatchResponse result = service.ingestBatch(List.of(
                reading("10:00:00", 50), reading("10:00:20", -5), reading("10:00:40", 55)));

        assertThat(result.received()).isEqualTo(3);
        assertThat(result.stored()).isEqualTo(2);
        assertThat(result.rejected()).isEqualTo(1);
        assertThat(result.errors().get(0)).startsWith("index 1");
    }

    @Test
    void duplicatesInDatabaseAndInsideBatchAreSkipped() {
        when(repository.findTimestamps(eq("VEH-001"), any(), any()))
                .thenReturn(List.of(LocalDateTime.of(2026, 12, 18, 10, 0, 0)));

        BatchResponse result = service.ingestBatch(List.of(
                reading("10:00:00", 50),   // already stored
                reading("10:00:20", 52),
                reading("10:00:20", 52))); // repeated inside the batch

        assertThat(result.stored()).isEqualTo(1);
        assertThat(result.duplicates()).isEqualTo(2);
    }

    @Test
    @SuppressWarnings("unchecked")
    void outOfOrderReadingsAreInsertedInTimeOrder() {
        service.ingestBatch(List.of(reading("10:00:40", 50), reading("10:00:00", 50), reading("10:00:20", 50)));

        ArgumentCaptor<List<Object[]>> rows = ArgumentCaptor.forClass(List.class);
        verify(jdbc).batchUpdate(contains("INTO telemetry_events"), rows.capture());
        List<Object> times = rows.getValue().stream().map(row -> row[1]).toList();
        assertThat(times).containsExactly(
                LocalDateTime.of(2026, 12, 18, 10, 0, 0),
                LocalDateTime.of(2026, 12, 18, 10, 0, 20),
                LocalDateTime.of(2026, 12, 18, 10, 0, 40));
    }

    @Test
    void oversizedBatchIsRefused() {
        List<TelemetryRequest> tooMany = Collections.nCopies(501, reading("10:00:00", 50));
        assertThatThrownBy(() -> service.ingestBatch(tooMany)).isInstanceOf(BadRequestException.class);
    }
}
