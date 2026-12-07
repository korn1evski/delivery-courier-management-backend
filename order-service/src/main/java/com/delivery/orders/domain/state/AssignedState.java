package com.delivery.orders.domain.state;

import com.delivery.orders.domain.model.Order;
import com.delivery.orders.domain.model.OrderStatus;

/** A courier is on the way to the pickup point. Can be picked up or still cancelled. */
public class AssignedState extends AbstractOrderState {

    @Override
    public void pickUp(Order order, int minute) {
        order.recordPickup(minute);
        order.changeStatus(OrderStatus.PICKED_UP, minute);
    }

    @Override
    public void cancel(Order order, int minute) {
        order.changeStatus(OrderStatus.CANCELLED, minute);
    }

    @Override
    public boolean canCancel() {
        return true;
    }
}
