package com.delivery.simulation.domain.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * BUILDER pattern.
 *
 * <p>Problem: a scenario has many settings (seed, order count, courier count, duration, grid size,
 * cell size), most with sensible defaults, plus a non-trivial generation step. A constructor with
 * seven parameters would be unreadable and easy to call with arguments in the wrong order.
 *
 * <p>Solution: a fluent builder with defaults and validation in {@link #build()}. The same seed
 * always produces the same scenario.
 */
public class ScenarioBuilder {

    private static final String[] COURIER_NAMES = {
            "Ana", "Ion", "Maria", "Mihai", "Elena", "Andrei", "Cristina", "Victor", "Irina", "Sergiu"
    };

    private String id = "scenario";
    private long seed = 42L;
    private int orderCount = 20;
    private int courierCount = 5;
    private int durationMinutes = 240;
    private int gridSize = 20;
    private double cellSizeKm = 0.25;

    public ScenarioBuilder id(String id) { this.id = id; return this; }
    public ScenarioBuilder seed(long seed) { this.seed = seed; return this; }
    public ScenarioBuilder orderCount(int orderCount) { this.orderCount = orderCount; return this; }
    public ScenarioBuilder courierCount(int courierCount) { this.courierCount = courierCount; return this; }
    public ScenarioBuilder durationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; return this; }
    public ScenarioBuilder gridSize(int gridSize) { this.gridSize = gridSize; return this; }
    public ScenarioBuilder cellSizeKm(double cellSizeKm) { this.cellSizeKm = cellSizeKm; return this; }

    public Scenario build() {
        validate();
        Random random = new Random(seed);

        // A few fixed pickup points (restaurants, shops, depots) shared by many orders.
        int pickupPointCount = Math.max(3, orderCount / 4);
        List<Point> pickupPoints = new ArrayList<>();
        for (int i = 0; i < pickupPointCount; i++) {
            pickupPoints.add(randomCell(random));
        }

        List<Courier> couriers = new ArrayList<>();
        VehicleType[] vehicles = VehicleType.values();
        for (int i = 0; i < courierCount; i++) {
            String name = COURIER_NAMES[i % COURIER_NAMES.length] + (i >= COURIER_NAMES.length ? " " + (i + 1) : "");
            couriers.add(new Courier("C" + (i + 1), name, vehicles[i % vehicles.length], randomCell(random)));
        }

        // Orders appear during the first 60% of the simulation, so there is time to deliver them.
        int lastCreationMinute = Math.max(1, (int) (durationMinutes * 0.6));
        OrderKind[] kinds = OrderKind.values();
        List<OrderSpec> specs = new ArrayList<>();
        for (int i = 0; i < orderCount; i++) {
            OrderKind kind = kinds[random.nextInt(kinds.length)];
            Point pickup = pickupPoints.get(random.nextInt(pickupPoints.size()));
            Point dropoff = randomCell(random);
            double weight = round1(kind.minWeightKg() + random.nextDouble() * (kind.maxWeightKg() - kind.minWeightKg()));
            int createdAt = random.nextInt(lastCreationMinute);
            boolean express = random.nextDouble() < 0.2;
            boolean insured = kind == OrderKind.PARCEL && random.nextDouble() < 0.4;
            specs.add(new OrderSpec("O" + (i + 1), kind, pickup, dropoff, weight, createdAt, express, insured));
        }
        specs.sort(Comparator.comparingInt(OrderSpec::createdAtMinute).thenComparing(OrderSpec::id));

        return new Scenario(id, seed, gridSize, cellSizeKm, durationMinutes, couriers, specs);
    }

    private void validate() {
        if (orderCount < 1 || orderCount > 500) throw new IllegalArgumentException("orderCount must be between 1 and 500");
        if (courierCount < 1 || courierCount > 100) throw new IllegalArgumentException("courierCount must be between 1 and 100");
        if (durationMinutes < 10) throw new IllegalArgumentException("durationMinutes must be at least 10");
        if (gridSize < 5) throw new IllegalArgumentException("gridSize must be at least 5");
        if (cellSizeKm <= 0) throw new IllegalArgumentException("cellSizeKm must be positive");
    }

    private Point randomCell(Random random) {
        return new Point(random.nextInt(gridSize), random.nextInt(gridSize));
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
