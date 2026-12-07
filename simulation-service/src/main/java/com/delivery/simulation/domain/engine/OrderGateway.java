package com.delivery.simulation.domain.engine;

import com.delivery.simulation.domain.model.OrderSpec;

/**
 * Port to order-service (domain layer defines it, infrastructure layer implements it over REST).
 * Calls are synchronous, so the simulation stays deterministic: the next step happens only after
 * order-service has accepted or rejected the transition.
 */
public interface OrderGateway {

    /**
     * Registers the order in order-service and returns its id there.
     *
     * @param routeKm pickup → drop-off distance, used by order-service to price the order
     */
    String createOrder(RunInfo run, OrderSpec spec, double routeKm, int minute);

    /**
     * Asks order-service to apply an action.
     *
     * @return true if accepted; false if the order's current state does not allow it
     */
    boolean apply(String externalOrderId, OrderAction action, int minute, String courierId, Double costMdl);

    /** Identifies the run so order-service and statistics-service can group events. */
    record RunInfo(String runId, String comparisonId, String strategy) {}
}
