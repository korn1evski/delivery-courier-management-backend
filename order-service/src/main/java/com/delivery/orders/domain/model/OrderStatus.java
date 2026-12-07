package com.delivery.orders.domain.model;

import com.delivery.orders.domain.state.AssignedState;
import com.delivery.orders.domain.state.CancelledState;
import com.delivery.orders.domain.state.CreatedState;
import com.delivery.orders.domain.state.DeliveredState;
import com.delivery.orders.domain.state.InTransitState;
import com.delivery.orders.domain.state.OrderState;
import com.delivery.orders.domain.state.PickedUpState;

/** Persisted status value. {@link #state()} maps it to its State-pattern object. */
public enum OrderStatus {
    CREATED(new CreatedState()),
    ASSIGNED(new AssignedState()),
    PICKED_UP(new PickedUpState()),
    IN_TRANSIT(new InTransitState()),
    DELIVERED(new DeliveredState()),
    CANCELLED(new CancelledState());

    private final OrderState state;

    OrderStatus(OrderState state) {
        this.state = state;
    }

    public OrderState state() {
        return state;
    }
}
