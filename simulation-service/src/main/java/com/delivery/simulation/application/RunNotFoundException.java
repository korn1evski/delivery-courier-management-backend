package com.delivery.simulation.application;

public class RunNotFoundException extends RuntimeException {
    public RunNotFoundException(String runId) {
        super("Simulation run not found: " + runId);
    }
}
