package com.delivery.simulation.domain.model;

/** Order types. The detailed business rules for each type live in order-service (Factory Method). */
public enum OrderKind {
    FOOD(0.5, 3.0),
    GROCERY(2.0, 10.0),
    PARCEL(0.5, 20.0);

    private final double minWeightKg;
    private final double maxWeightKg;

    OrderKind(double minWeightKg, double maxWeightKg) {
        this.minWeightKg = minWeightKg;
        this.maxWeightKg = maxWeightKg;
    }

    public double minWeightKg() { return minWeightKg; }
    public double maxWeightKg() { return maxWeightKg; }
}
