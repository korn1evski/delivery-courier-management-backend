package com.delivery.simulation.domain.dispatch;

public enum StrategyType {
    NEAREST,
    LOWEST_COST,
    LEAST_LOADED;

    public DispatchStrategy create() {
        return switch (this) {
            case NEAREST -> new NearestCourierStrategy();
            case LOWEST_COST -> new LowestCostStrategy();
            case LEAST_LOADED -> new LeastLoadedStrategy();
        };
    }
}
