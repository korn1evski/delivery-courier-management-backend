package com.delivery.simulation.domain.dispatch;

import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.OrderSpec;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Chooses the eligible courier closest to the pickup point. */
public class NearestCourierStrategy implements DispatchStrategy {

    @Override
    public Optional<Courier> select(OrderSpec order, List<Courier> eligible, DispatchContext ctx) {
        return eligible.stream().min(
                Comparator.comparingDouble((Courier c) -> ctx.routing().distanceKm(c.getPosition(), order.pickup()))
                        .thenComparing(Courier::getId));
    }

    @Override
    public StrategyType type() {
        return StrategyType.NEAREST;
    }
}
