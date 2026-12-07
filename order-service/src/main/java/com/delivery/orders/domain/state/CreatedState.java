package com.delivery.orders.domain.state;

import com.delivery.orders.domain.model.Order;
import com.delivery.orders.domain.model.OrderStatus;

/** Waiting for a courier. Can be assigned or cancelled. */
public class CreatedState extends AbstractOrderState {

    @Override
    public void assign(Order order, String courierId, int minute) {
        if (courierId == null || courierId.isBlank()) {
            throw new IllegalArgumentException("courierId is required to assign an order");
        }
        order.recordAssignment(courierId, minute);
        order.changeStatus(OrderStatus.ASSIGNED, minute);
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
