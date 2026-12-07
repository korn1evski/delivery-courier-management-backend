package com.delivery.orders.domain.model;

/** Input data for creating an order, before its type-specific rules are applied. */
public record OrderDraft(
        String runId,
        String comparisonId,
        String strategy,
        String simulationOrderId,
        double weightKg,
        double pickupX,
        double pickupY,
        double dropoffX,
        double dropoffY,
        double routeKm,
        boolean express,
        boolean insured,
        int createdAtMinute) {
}
