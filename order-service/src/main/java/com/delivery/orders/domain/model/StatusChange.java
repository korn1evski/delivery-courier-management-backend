package com.delivery.orders.domain.model;

/** A status transition that happened inside the aggregate and has not been published yet. */
public record StatusChange(OrderStatus from, OrderStatus to, int minute) {
}
