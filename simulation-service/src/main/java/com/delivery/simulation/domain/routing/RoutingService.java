package com.delivery.simulation.domain.routing;

import com.delivery.simulation.domain.model.Point;
import com.delivery.simulation.domain.model.VehicleType;

/**
 * Target interface of the ADAPTER pattern: the only routing API the rest of the simulation uses.
 * Implementations adapt calculators with different, incompatible APIs.
 */
public interface RoutingService {

    /** Road distance between two grid points, in kilometres. */
    double distanceKm(Point from, Point to);

    /** Kilometres represented by one grid cell (used to convert vehicle speed into cell movement). */
    double cellSizeKm();

    /** Estimated travel time for a vehicle, in minutes. */
    default double travelMinutes(Point from, Point to, VehicleType vehicle) {
        return distanceKm(from, to) / vehicle.speedKmh() * 60.0;
    }

    String name();
}
