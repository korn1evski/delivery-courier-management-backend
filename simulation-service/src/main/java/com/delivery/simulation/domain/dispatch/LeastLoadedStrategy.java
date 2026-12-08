package com.delivery.simulation.domain.dispatch;

import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.OrderSpec;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Chooses the eligible courier with the fewest completed deliveries in the current run,
 * breaking ties by distance to the pickup point. Spreads work more evenly.
 */
public class LeastLoadedStrategy implements DispatchStrategy {

    @Override
    public Optional<Courier> select(OrderSpec order, List<Courier> eligible, DispatchContext ctx) {
        return eligible.stream().min(
                Comparator.comparingInt(Courier::getCompletedDeliveries)
                        .thenComparingDouble(c -> ctx.routing().distanceKm(c.getPosition(), order.pickup()))
                        .thenComparing(Courier::getId));
    }

    @Override
    public double score(Courier courier, OrderSpec order, DispatchContext ctx) {
        return courier.getCompletedDeliveries();
    }

    @Override
    public String scoreLabel() {
        return "Deliveries completed so far (ties: nearest)";
    }

    @Override
    public StrategyType type() {
        return StrategyType.LEAST_LOADED;
    }
}
