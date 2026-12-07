package com.delivery.simulation.application;

import com.delivery.simulation.domain.dispatch.StrategyType;

/** User-facing settings for a new run or comparison. Null fields fall back to builder defaults. */
public record SimulationConfig(
        Integer orderCount,
        Integer courierCount,
        Integer durationMinutes,
        Long seed,
        Integer gridSize,
        StrategyType strategy,
        RoutingMode routingMode) {

    public enum RoutingMode { GRID, MAP_API }
}
