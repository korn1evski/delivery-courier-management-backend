package com.delivery.simulation.domain.dispatch;

import com.delivery.simulation.domain.routing.RoutingService;

/** Shared services that eligibility handlers and strategies may need. */
public record DispatchContext(RoutingService routing, CostEstimator costEstimator, int currentMinute) {
}
