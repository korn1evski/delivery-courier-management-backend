package com.delivery.orders.domain.state;

import com.delivery.orders.domain.model.Order;
import com.delivery.orders.domain.model.OrderStatus;

/** On the way to the customer. The only valid action is delivery. */
public class InTransitState extends AbstractOrderState {

    @Override
    public void deliver(Order order, int minute, double deliveryCostMdl) {
        if (deliveryCostMdl < 0) {
            throw new IllegalArgumentException("deliveryCostMdl cannot be negative");
        }
        order.recordDelivery(minute, deliveryCostMdl);
        order.changeStatus(OrderStatus.DELIVERED, minute);
    }
}
