package com.delivery.simulation.domain.dispatch.eligibility;

import com.delivery.simulation.domain.dispatch.DispatchContext;
import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.OrderSpec;

import java.util.List;

/** Keeps only couriers that are not on a delivery. */
public class AvailabilityHandler extends EligibilityHandler {

    @Override
    protected List<Courier> apply(OrderSpec order, List<Courier> candidates, DispatchContext ctx) {
        return candidates.stream().filter(Courier::isAvailable).toList();
    }

    @Override
    protected String rule(OrderSpec order) {
        return "Available (not on a delivery)";
    }
}
