package com.delivery.orders.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import com.delivery.orders.domain.model.OrderStatus;
import com.delivery.orders.domain.model.OrderType;

/** Database row for an order. Kept separate from the domain model so JPA stays in this layer. */
@Entity
@Table(name = "orders", indexes = @Index(name = "idx_orders_run", columnList = "runId"))
public class OrderEntity {

    @Id
    public String id;
    public String runId;
    public String comparisonId;
    public String strategy;
    public String simulationOrderId;

    @Enumerated(EnumType.STRING)
    public OrderType type;
    @Enumerated(EnumType.STRING)
    public OrderStatus status;

    public double weightKg;
    public double pickupX;
    public double pickupY;
    public double dropoffX;
    public double dropoffY;
    public double routeKm;
    public boolean express;
    public boolean insured;

    public int createdAtMinute;
    public Integer assignedAt;
    public Integer pickedUpAt;
    public Integer deliveredAt;
    public Integer cancelledAt;
    public String courierId;
    public Double deliveryCostMdl;
    public double customerPriceMdl;

    @Column(length = 1000)
    public String priceBreakdown;
}
