package com.delivery.simulation.infrastructure.scheduling;

import com.delivery.simulation.application.SimulationFacade;
import com.delivery.simulation.infrastructure.streaming.RunStreamRegistry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Drives the virtual clock of RUNNING simulations in real time (one virtual minute per tick)
 * and pushes the new state to connected dashboards.
 */
@Component
public class SimulationTicker {

    private final SimulationFacade facade;
    private final RunStreamRegistry streams;

    public SimulationTicker(SimulationFacade facade, RunStreamRegistry streams) {
        this.facade = facade;
        this.streams = streams;
    }

    @Scheduled(fixedDelayString = "${simulation.tick-interval-ms}")
    public void tick() {
        facade.tickRunningRuns();
        streams.broadcastAll();
        streams.completeFinished();
    }
}
