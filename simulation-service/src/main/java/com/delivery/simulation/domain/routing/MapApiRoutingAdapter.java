package com.delivery.simulation.domain.routing;

import com.delivery.simulation.domain.model.Point;

/**
 * ADAPTER pattern (adapter #2).
 *
 * <p>Places the grid over Chișinău (origin at the city centre) and translates grid cells into
 * latitude/longitude for the map client, then translates metres back into kilometres. Switching
 * routing mode is a configuration change; no simulation code changes.
 */
public class MapApiRoutingAdapter implements RoutingService {

    private static final double ORIGIN_LAT = 47.0105;
    private static final double ORIGIN_LNG = 28.8638;
    private static final double KM_PER_DEGREE_LAT = 111.32;

    private final ThirdPartyMapClient client;
    private final double cellSizeKm;

    public MapApiRoutingAdapter(ThirdPartyMapClient client, double cellSizeKm) {
        this.client = client;
        this.cellSizeKm = cellSizeKm;
    }

    @Override
    public double distanceKm(Point from, Point to) {
        double[] a = toLatLng(from);
        double[] b = toLatLng(to);
        return client.route(a[0], a[1], b[0], b[1]).meters() / 1000.0;
    }

    @Override
    public double cellSizeKm() {
        return cellSizeKm;
    }

    @Override
    public String name() {
        return "map-api";
    }

    private double[] toLatLng(Point p) {
        double lat = ORIGIN_LAT + (p.y() * cellSizeKm) / KM_PER_DEGREE_LAT;
        double kmPerDegreeLng = KM_PER_DEGREE_LAT * Math.cos(Math.toRadians(ORIGIN_LAT));
        double lng = ORIGIN_LNG + (p.x() * cellSizeKm) / kmPerDegreeLng;
        return new double[]{lat, lng};
    }
}
