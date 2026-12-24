package fleet_telemetry_dashboard.engine;

import fleet_telemetry_dashboard.model.TelemetryEvent;
import fleet_telemetry_dashboard.model.Trip;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class TripDetectorTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 18, 10, 0, 0);
    private final TripDetector detector = new TripDetector();

    /** A reading at T0 + seconds. Latitude is what moves; longitude is fixed. */
    private TelemetryEvent reading(int seconds, double lat, double speed, boolean ignition) {
        TelemetryEvent e = new TelemetryEvent();
        e.setVehicleId("VEH-001");
        e.setTs(T0.plusSeconds(seconds));
        e.setLat(lat);
        e.setLon(77.0);
        e.setSpeedKmh(speed);
        e.setIgnition(ignition);
        return e;
    }

    @Test
    void oneCleanTrip() {
        List<Trip> trips = detector.detect(List.of(
                reading(0, 12.00, 40, true),
                reading(60, 12.01, 55, true),
                reading(120, 12.02, 60, true),
                reading(180, 12.02, 0, false)));

        assertThat(trips).hasSize(1);
        Trip t = trips.get(0);
        assertThat(t.getStartTs()).isEqualTo(T0);
        assertThat(t.getEndTs()).isEqualTo(T0.plusSeconds(180));
        assertThat(t.getDistanceKm()).isCloseTo(2.224, within(0.01));
        assertThat(t.getMaxSpeedKmh()).isEqualTo(60.0);
    }

    @Test
    void ignitionOffSeparatesTwoTrips() {
        List<Trip> trips = detector.detect(List.of(
                reading(0, 12.00, 40, true),
                reading(60, 12.01, 50, true),
                reading(120, 12.01, 0, false),
                reading(180, 12.01, 0, false),      // parked
                reading(600, 12.10, 45, true),
                reading(660, 12.11, 50, true),
                reading(720, 12.11, 0, false)));

        assertThat(trips).hasSize(2);
        assertThat(trips.get(0).getEndTs()).isEqualTo(T0.plusSeconds(120));
        assertThat(trips.get(1).getStartTs()).isEqualTo(T0.plusSeconds(600));
    }

    @Test
    void gapOverTenMinutesEndsTheTrip() {
        List<Trip> trips = detector.detect(List.of(
                reading(0, 12.00, 40, true),
                reading(60, 12.01, 50, true),
                reading(760, 12.05, 40, true),      // 700 s after the previous reading
                reading(820, 12.06, 50, true),
                reading(880, 12.06, 0, false)));

        assertThat(trips).hasSize(2);
        assertThat(trips.get(0).getEndTs()).isEqualTo(T0.plusSeconds(60));
        assertThat(trips.get(0).getDistanceKm()).isCloseTo(1.112, within(0.01));
        assertThat(trips.get(1).getStartTs()).isEqualTo(T0.plusSeconds(760));
    }

    @Test
    void singleReadingIsNotATrip() {
        assertThat(detector.detect(List.of(reading(0, 12.00, 40, true)))).isEmpty();
    }

    @Test
    void tripThatIsStillOpenIsNotReturned() {
        List<Trip> trips = detector.detect(List.of(
                reading(0, 12.00, 40, true),
                reading(60, 12.01, 50, true),
                reading(120, 12.02, 55, true)));

        assertThat(trips).isEmpty();
    }

    @Test
    void haversineMatchesKnownDistance() {
        // 0.01 degrees of latitude is about 1.112 km
        assertThat(TripDetector.haversineKm(12.00, 77.0, 12.01, 77.0)).isCloseTo(1.112, within(0.005));
    }
}
