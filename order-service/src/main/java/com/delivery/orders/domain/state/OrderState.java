package com.delivery.orders.domain.state;

import com.delivery.orders.domain.model.Order;

/**
 * STATE pattern.
 *
 * <p>Problem: what an order may do depends on its status (it can be cancelled before pickup but not
 * after; it can only be delivered while in transit). A switch on the status inside every operation
 * would repeat the same conditions in many places and grow with every new status.
 *
 * <p>Solution: each status is a class that implements only the transitions valid for it. Everything
 * else falls back to {@link AbstractOrderState}, which rejects the action. {@link Order} delegates
 * every action to its current state object.
 *
 * <p>Lifecycle: CREATED → ASSIGNED → PICKED_UP → IN_TRANSIT → DELIVERED, with CANCELLED allowed
 * from CREATED and ASSIGNED.
 */
public interface OrderState {

    void assign(Order order, String courierId, int minute);

    void pickUp(Order order, int minute);

    void startTransit(Order order, int minute);

    void deliver(Order order, int minute, double deliveryCostMdl);

    void cancel(Order order, int minute);

    /** Whether cancellation is possible now (used by the UI to show or hide the button). */
    boolean canCancel();
}
