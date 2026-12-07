package com.delivery.simulation.domain.engine;

/** Actions the simulation asks order-service to apply. order-service decides if they are valid. */
public enum OrderAction {
    ASSIGN,
    PICK_UP,
    START_TRANSIT,
    DELIVER,
    CANCEL
}
