package fleet_telemetry_dashboard.repository;

import fleet_telemetry_dashboard.model.TelemetryEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TelemetryEventRepositoryTest {

    @Autowired
    private TelemetryEventRepository repository;

    private TelemetryEvent newEvent(String vehicleId, LocalDateTime ts, double speed) {
        TelemetryEvent e = new TelemetryEvent();
        e.setVehicleId(vehicleId);
        e.setTs(ts);
        e.setLat(13.0827);
        e.setLon(80.2707);
        e.setSpeedKmh(speed);
        e.setFuelPct(75.5);
        e.setEngineTempC(90.0);
        e.setRpm(2200);
        e.setIgnition(true);
        return e;
    }

    @Test
    void savesAndReadsTelemetryEvent() {
        LocalDateTime ts = LocalDateTime.of(2026, 12, 18, 10, 0, 0);
        repository.saveAndFlush(newEvent("VEH-001", ts, 62.5));

        List<TelemetryEvent> events = repository.findByVehicleIdOrderByTsAsc("VEH-001");

        assertThat(events).hasSize(1);
        TelemetryEvent found = events.get(0);
        assertThat(found.getId()).isNotNull();
        assertThat(found.getVehicleId()).isEqualTo("VEH-001");
        assertThat(found.getSpeedKmh()).isEqualTo(62.5);
        assertThat(found.getTs()).isEqualTo(ts);
        assertThat(found.isIgnition()).isTrue();
    }

    @Test
    void rejectsDuplicateReadingForSameVehicleAndTime() {
        LocalDateTime ts = LocalDateTime.of(2026, 12, 18, 10, 0, 0);
        repository.saveAndFlush(newEvent("VEH-001", ts, 50.0));

        assertThatThrownBy(() -> repository.saveAndFlush(newEvent("VEH-001", ts, 55.0)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
