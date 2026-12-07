package com.delivery.orders.infrastructure.listeners;

import com.delivery.orders.domain.event.OrderEventListener;
import com.delivery.orders.domain.event.OrderStatusChangedEvent;
import com.delivery.orders.infrastructure.persistence.OrderHistoryEntity;
import com.delivery.orders.infrastructure.persistence.OrderHistoryJpaRepository;

/** Observer #1: writes every status change to the audit table. */
public class OrderHistoryListener implements OrderEventListener {

    private final OrderHistoryJpaRepository history;

    public OrderHistoryListener(OrderHistoryJpaRepository history) {
        this.history = history;
    }

    @Override
    public void onStatusChanged(OrderStatusChangedEvent event) {
        OrderHistoryEntity row = new OrderHistoryEntity();
        row.orderId = event.orderId();
        row.fromStatus = event.fromStatus();
        row.toStatus = event.toStatus();
        row.minute = event.minute();
        row.courierId = event.courierId();
        history.save(row);
    }
}
