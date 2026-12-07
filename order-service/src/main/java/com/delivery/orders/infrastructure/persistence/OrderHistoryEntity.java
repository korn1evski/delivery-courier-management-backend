package com.delivery.orders.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** Audit trail row: one per status change. */
@Entity
@Table(name = "order_history", indexes = @Index(name = "idx_history_order", columnList = "orderId"))
public class OrderHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String orderId;
    public String fromStatus;
    public String toStatus;
    public int minute;
    public String courierId;
}
