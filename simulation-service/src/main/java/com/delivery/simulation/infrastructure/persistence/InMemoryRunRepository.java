package com.delivery.simulation.infrastructure.persistence;

import com.delivery.simulation.application.RunRepository;
import com.delivery.simulation.domain.engine.SimulationRun;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryRunRepository implements RunRepository {

    private final Map<String, SimulationRun> runs = new ConcurrentHashMap<>();

    @Override
    public void save(SimulationRun run) {
        runs.put(run.getId(), run);
    }

    @Override
    public Optional<SimulationRun> findById(String id) {
        return Optional.ofNullable(runs.get(id));
    }

    @Override
    public Collection<SimulationRun> findAll() {
        return List.copyOf(runs.values());
    }
}
