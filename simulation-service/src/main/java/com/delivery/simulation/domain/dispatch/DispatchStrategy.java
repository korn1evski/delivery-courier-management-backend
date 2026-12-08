package com.delivery.simulation.domain.dispatch;

import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.OrderSpec;

import java.util.List;
import java.util.Optional;

/**
 * STRATEGY pattern.
 *
 * <p>Problem: the project must compare several courier-selection algorithms on the same scenario.
 * An if/else on a "mode" flag inside the simulation loop would mix all algorithms together and
 * require editing the loop for every new algorithm.
 *
 * <p>Solution: each algorithm is a separate class behind this interface. The simulation run only
 * calls {@link #select}; the algorithm is chosen when the run is created.
 *
 * <p>Implementations must be deterministic (explicit tie-breaks) so runs are reproducible.
 */
public interface DispatchStrategy {

    /**
     * @param order    the order waiting for a courier
     * @param eligible couriers that passed the eligibility chain (never empty)
     */
    Optional<Courier> select(OrderSpec order, List<Courier> eligible, DispatchContext context);

    /** The value this strategy minimises for a courier (used to explain the decision). */
    double score(Courier courier, OrderSpec order, DispatchContext context);

    /** What {@link #score} measures, e.g. "Distance to pickup (km)". */
    String scoreLabel();

    StrategyType type();
}
