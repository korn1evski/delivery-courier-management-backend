package com.delivery.simulation.application;

import com.delivery.simulation.domain.engine.SimulationRun;

import java.util.Collection;
import java.util.Optional;

/** Port for storing active runs. Runs live in memory: they are short-lived and change every tick. */
public interface RunRepository {
    void save(SimulationRun run);
    Optional<SimulationRun> findById(String id);
    Collection<SimulationRun> findAll();
}
