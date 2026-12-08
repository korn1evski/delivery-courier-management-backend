package com.delivery.simulation.domain.dispatch.eligibility;

import com.delivery.simulation.domain.dispatch.DispatchContext;
import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.OrderSpec;

import java.util.List;

/** Keeps only couriers whose vehicle can carry the order's weight. */
public class CapacityHandler extends EligibilityHandler {

    @Override
    protected List<Courier> apply(OrderSpec order, List<Courier> candidates, DispatchContext ctx) {
        return candidates.stream()
                .filter(c -> c.getVehicle().maxWeightKg() >= order.weightKg())
                .toList();
    }

    @Override
    protected String rule(OrderSpec order) {
        return "Vehicle can carry " + order.weightKg() + " kg";
    }
}
