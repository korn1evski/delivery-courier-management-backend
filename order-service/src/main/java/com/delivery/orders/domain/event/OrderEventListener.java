package com.delivery.orders.domain.event;

/** Observer interface. */
public interface OrderEventListener {
    void onStatusChanged(OrderStatusChangedEvent event);
}
