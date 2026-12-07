package com.delivery.simulation.domain.dispatch;

import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.OrderSpec;
import com.delivery.simulation.domain.model.VehicleType;
import com.delivery.simulation.domain.routing.RoutingService;

/** Operating cost of a delivery for the delivery company, in MDL. */
public class CostEstimator {

    private final RoutingService routing;

    public CostEstimator(RoutingService routing) {
        this.routing = routing;
    }

    /** Estimated cost before assignment: courier → pickup → drop-off. */
    public double estimate(Courier courier, OrderSpec order) {
        double km = routing.distanceKm(courier.getPosition(), order.pickup())
                + routing.distanceKm(order.pickup(), order.dropoff());
        return actualCost(courier.getVehicle(), km);
    }

    /** Cost based on the kilometres actually travelled for the order. */
    public double actualCost(VehicleType vehicle, double km) {
        return round2(vehicle.fixedFee() + vehicle.costPerKm() * km);
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
