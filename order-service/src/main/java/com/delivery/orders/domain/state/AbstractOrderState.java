package com.delivery.orders.domain.state;

import com.delivery.orders.domain.model.Order;

/** Default behaviour: every action is rejected. Concrete states override only what they allow. */
public abstract class AbstractOrderState implements OrderState {

    @Override
    public void assign(Order order, String courierId, int minute) {
        throw new InvalidTransitionException(order.getStatus(), "assign");
    }

    @Override
    public void pickUp(Order order, int minute) {
        throw new InvalidTransitionException(order.getStatus(), "pick up");
    }

    @Override
    public void startTransit(Order order, int minute) {
        throw new InvalidTransitionException(order.getStatus(), "start transit");
    }

    @Override
    public void deliver(Order order, int minute, double deliveryCostMdl) {
        throw new InvalidTransitionException(order.getStatus(), "deliver");
    }

    @Override
    public void cancel(Order order, int minute) {
        throw new InvalidTransitionException(order.getStatus(), "cancel");
    }

    @Override
    public boolean canCancel() {
        return false;
    }
}
