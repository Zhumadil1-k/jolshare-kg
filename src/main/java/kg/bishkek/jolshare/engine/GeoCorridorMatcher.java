package kg.bishkek.jolshare.engine;

import org.springframework.stereotype.Component;

/**
 * Находит кратчайшее расстояние от выбранной точки посадки до дорожного коридора.
 * Земля моделируется сферой: формула Хаверсина даёт стабильные расстояния между
 * координатами, а сферическая cross-track формула — перпендикуляр до дуги маршрута.
 */
@Component
public class GeoCorridorMatcher {
    private static final double EARTH_RADIUS_METERS = 6_371_000.0;
    public static final double MAX_PICKUP_DETOUR_METERS = 600.0;

    public record CorridorMatch(double distanceMeters, boolean withinPickupCorridor) {}

    public double distanceBetweenMeters(double firstLat, double firstLng, double secondLat, double secondLng) {
        validateCoordinates(firstLat, firstLng);
        validateCoordinates(secondLat, secondLng);
        return haversineMeters(firstLat, firstLng, secondLat, secondLng);
    }

    public CorridorMatch match(double pickupLat, double pickupLng, double startLat, double startLng,
                               double endLat, double endLng) {
        validateCoordinates(pickupLat, pickupLng);
        validateCoordinates(startLat, startLng);
        validateCoordinates(endLat, endLng);

        double segmentMeters = haversineMeters(startLat, startLng, endLat, endLng);
        double fromStartMeters = haversineMeters(startLat, startLng, pickupLat, pickupLng);
        double distance;

        if (segmentMeters < 0.01 || fromStartMeters < 0.01) {
            distance = fromStartMeters;
        } else {
            double startBearing = bearingRadians(startLat, startLng, endLat, endLng);
            double pickupBearing = bearingRadians(startLat, startLng, pickupLat, pickupLng);
            double angularFromStart = fromStartMeters / EARTH_RADIUS_METERS;
            double crossTrack = Math.asin(clamp(Math.sin(angularFromStart)
                    * Math.sin(pickupBearing - startBearing), -1.0, 1.0));
            double alongTrack = Math.atan2(Math.sin(angularFromStart)
                            * Math.cos(pickupBearing - startBearing),
                    Math.cos(angularFromStart));
            double alongTrackMeters = alongTrack * EARTH_RADIUS_METERS;

            if (alongTrackMeters < 0) {
                distance = fromStartMeters;
            } else if (alongTrackMeters > segmentMeters) {
                distance = haversineMeters(endLat, endLng, pickupLat, pickupLng);
            } else {
                distance = Math.abs(crossTrack) * EARTH_RADIUS_METERS;
            }
        }

        return new CorridorMatch(distance, distance <= MAX_PICKUP_DETOUR_METERS);
    }

    private double haversineMeters(double lat1, double lng1, double lat2, double lng2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double deltaPhi = Math.toRadians(lat2 - lat1);
        double deltaLambda = Math.toRadians(lng2 - lng1);
        double a = Math.sin(deltaPhi / 2) * Math.sin(deltaPhi / 2)
                + Math.cos(phi1) * Math.cos(phi2)
                * Math.sin(deltaLambda / 2) * Math.sin(deltaLambda / 2);
        return 2 * EARTH_RADIUS_METERS * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private double bearingRadians(double lat1, double lng1, double lat2, double lng2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double deltaLambda = Math.toRadians(lng2 - lng1);
        return Math.atan2(Math.sin(deltaLambda) * Math.cos(phi2),
                Math.cos(phi1) * Math.sin(phi2)
                        - Math.sin(phi1) * Math.cos(phi2) * Math.cos(deltaLambda));
    }

    private void validateCoordinates(double latitude, double longitude) {
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Некорректные географические координаты");
        }
    }

    private double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
