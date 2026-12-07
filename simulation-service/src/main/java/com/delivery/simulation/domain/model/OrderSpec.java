package com.delivery.simulation.domain.model;

/**
 * Immutable description of an order that will appear during the simulation.
 * Part of the scenario, so every run of the same scenario gets identical orders.
 */
public record OrderSpec(
        String id,
        OrderKind kind,
        Point pickup,
        Point dropoff,
        double weightKg,
        int createdAtMinute,
        boolean express,
        boolean insured) {
}
