package com.delivery.orders.domain.state;

import com.delivery.orders.domain.model.Order;
import com.delivery.orders.domain.model.OrderStatus;

/** The courier has the goods. Cancellation is no longer possible. */
public class PickedUpState extends AbstractOrderState {

    @Override
    public void startTransit(Order order, int minute) {
        order.changeStatus(OrderStatus.IN_TRANSIT, minute);
    }
}
