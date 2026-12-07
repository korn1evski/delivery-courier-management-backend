package com.delivery.simulation.domain.model;

import java.util.List;

/**
 * PROTOTYPE pattern.
 *
 * <p>Problem: to compare dispatch strategies fairly, every run must start from exactly the same
 * orders and courier positions. Regenerating the scenario risks differences; sharing one
 * mutable scenario lets one run corrupt the next (couriers move, workloads grow).
 *
 * <p>Solution: a scenario is built once ({@link ScenarioBuilder}), then each run receives
 * {@link #copy()} — a deep copy of the mutable parts (couriers). Order specs are immutable
 * records, so they can be shared safely.
 */
public final class Scenario {

    private final String id;
    private final long seed;
    private final int gridSize;
    private final double cellSizeKm;
    private final int durationMinutes;
    private final List<Courier> couriers;
    private final List<OrderSpec> orderSpecs;

    Scenario(String id, long seed, int gridSize, double cellSizeKm, int durationMinutes,
             List<Courier> couriers, List<OrderSpec> orderSpecs) {
        this.id = id;
        this.seed = seed;
        this.gridSize = gridSize;
        this.cellSizeKm = cellSizeKm;
        this.durationMinutes = durationMinutes;
        this.couriers = List.copyOf(couriers);
        this.orderSpecs = List.copyOf(orderSpecs);
    }

    /** Independent copy: mutating couriers of the copy never affects this scenario. */
    public Scenario copy() {
        List<Courier> copiedCouriers = couriers.stream().map(Courier::copy).toList();
        return new Scenario(id, seed, gridSize, cellSizeKm, durationMinutes, copiedCouriers, orderSpecs);
    }

    public String getId() { return id; }
    public long getSeed() { return seed; }
    public int getGridSize() { return gridSize; }
    public double getCellSizeKm() { return cellSizeKm; }
    public int getDurationMinutes() { return durationMinutes; }
    public List<Courier> getCouriers() { return couriers; }
    public List<OrderSpec> getOrderSpecs() { return orderSpecs; }
}
