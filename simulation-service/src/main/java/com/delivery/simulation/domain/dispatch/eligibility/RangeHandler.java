package com.delivery.simulation.domain.dispatch.eligibility;

import com.delivery.simulation.domain.dispatch.DispatchContext;
import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.OrderSpec;

import java.util.List;

/** Keeps only couriers whose vehicle range covers courier → pickup → drop-off. */
public class RangeHandler extends EligibilityHandler {

    @Override
    protected List<Courier> apply(OrderSpec order, List<Courier> candidates, DispatchContext ctx) {
        double deliveryKm = ctx.routing().distanceKm(order.pickup(), order.dropoff());
        return candidates.stream()
                .filter(c -> ctx.routing().distanceKm(c.getPosition(), order.pickup()) + deliveryKm
                        <= c.getVehicle().maxRouteKm())
                .toList();
    }

    @Override
    protected String rule(OrderSpec order) {
        return "Route within the vehicle's range";
    }
}
