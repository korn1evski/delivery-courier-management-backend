package com.delivery.simulation.domain.engine;

/** One line in a run's event log (shown in the dashboard). */
public record SimulationEvent(int minute, String type, String message) {
}
