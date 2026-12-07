package com.delivery.orders.domain.state;

import com.delivery.orders.domain.model.OrderStatus;

public class InvalidTransitionException extends RuntimeException {
    public InvalidTransitionException(OrderStatus current, String action) {
        super("Action '" + action + "' is not allowed when the order is " + current);
    }
}
