package com.delivery.simulation.domain.dispatch;

import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.OrderSpec;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Chooses the eligible courier with the lowest estimated delivery cost in MDL. */
public class LowestCostStrategy implements DispatchStrategy {

    @Override
    public Optional<Courier> select(OrderSpec order, List<Courier> eligible, DispatchContext ctx) {
        return eligible.stream().min(
                Comparator.comparingDouble((Courier c) -> ctx.costEstimator().estimate(c, order))
                        .thenComparingDouble(c -> ctx.routing().distanceKm(c.getPosition(), order.pickup()))
                        .thenComparing(Courier::getId));
    }

    @Override
    public double score(Courier courier, OrderSpec order, DispatchContext ctx) {
        return ctx.costEstimator().estimate(courier, order);
    }

    @Override
    public String scoreLabel() {
        return "Estimated delivery cost (MDL)";
    }

    @Override
    public StrategyType type() {
        return StrategyType.LOWEST_COST;
    }
}
