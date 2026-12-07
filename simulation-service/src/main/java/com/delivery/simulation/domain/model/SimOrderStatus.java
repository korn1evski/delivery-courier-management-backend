package com.delivery.simulation.domain.model;

/**
 * The simulation's local view of an order status. The authoritative lifecycle rules
 * (State pattern) live in order-service; this enum only mirrors the accepted result.
 */
public enum SimOrderStatus {
    CREATED,
    ASSIGNED,
    PICKED_UP,
    IN_TRANSIT,
    DELIVERED,
    CANCELLED;

    public boolean isTerminal() {
        return this == DELIVERED || this == CANCELLED;
    }
}
