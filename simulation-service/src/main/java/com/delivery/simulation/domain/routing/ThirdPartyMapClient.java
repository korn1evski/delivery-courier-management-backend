package com.delivery.simulation.domain.routing;

/**
 * Adaptee #2: stands in for an external map/routing library (for example an OSRM or Google client).
 * It uses latitude/longitude and returns metres and seconds — a completely different API.
 * The result is computed locally (great-circle distance × road factor) so the demo works offline.
 */
public class ThirdPartyMapClient {

    public record RouteResponse(double meters, double seconds) {}

    private static final double EARTH_RADIUS_M = 6_371_000;
    private static final double ROAD_FACTOR = 1.3;
    private static final double AVERAGE_SPEED_MPS = 30_000.0 / 3600.0;

    public RouteResponse route(double fromLat, double fromLng, double toLat, double toLng) {
        double dLat = Math.toRadians(toLat - fromLat);
        double dLng = Math.toRadians(toLng - fromLng);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(fromLat)) * Math.cos(Math.toRadians(toLat))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double meters = 2 * EARTH_RADIUS_M * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * ROAD_FACTOR;
        return new RouteResponse(meters, meters / AVERAGE_SPEED_MPS);
    }
}
