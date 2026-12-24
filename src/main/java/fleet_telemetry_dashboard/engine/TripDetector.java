package fleet_telemetry_dashboard.engine;

import fleet_telemetry_dashboard.model.TelemetryEvent;
import fleet_telemetry_dashboard.model.Trip;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Turns a time-ordered list of readings for ONE vehicle into finished trips. */
public class TripDetector {

    static final Duration MAX_GAP = Duration.ofMinutes(10);
    static final double MIN_TRIP_KM = 0.1;

    public List<Trip> detect(List<TelemetryEvent> readings) {
        List<Trip> trips = new ArrayList<>();
        TelemetryEvent first = null;   // first reading of the open trip (null = no open trip)
        TelemetryEvent prev = null;    // previous reading
        double km = 0;
        double maxSpeed = 0;

        for (TelemetryEvent r : readings) {
            if (first != null && Duration.between(prev.getTs(), r.getTs()).compareTo(MAX_GAP) > 0) {
                close(trips, first, prev, km, maxSpeed);   // data gap: trip ended at the last reading seen
                first = null;
            }
            if (r.isIgnition()) {
                if (first == null) {
                    first = r;
                    km = 0;
                    maxSpeed = r.getSpeedKmh();
                } else {
                    km += haversineKm(prev.getLat(), prev.getLon(), r.getLat(), r.getLon());
                    maxSpeed = Math.max(maxSpeed, r.getSpeedKmh());
                }
            } else if (first != null) {                    // ignition off: the trip is finished
                km += haversineKm(prev.getLat(), prev.getLon(), r.getLat(), r.getLon());
                close(trips, first, r, km, maxSpeed);
                first = null;
            }
            prev = r;
        }
        return trips;   // a trip that is still open is not finished, so it is not returned
    }

    private void close(List<Trip> trips, TelemetryEvent first, TelemetryEvent last, double km, double maxSpeed) {
        if (km < MIN_TRIP_KM) {
            return;   // noise, or a trip with a single point
        }
        Trip trip = new Trip();
        trip.setVehicleId(first.getVehicleId());
        trip.setStartTs(first.getTs());
        trip.setEndTs(last.getTs());
        trip.setDistanceKm(Math.round(km * 1000.0) / 1000.0);
        trip.setMaxSpeedKmh(maxSpeed);
        trip.setIdleSeconds(0);   // idle time is added on Day 7
        trips.add(trip);
    }

    /** Great-circle distance between two GPS points, in kilometres. */
    static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
