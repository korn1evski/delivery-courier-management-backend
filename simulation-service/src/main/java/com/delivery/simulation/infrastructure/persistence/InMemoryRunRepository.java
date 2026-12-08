package com.delivery.simulation.infrastructure.persistence;

import com.delivery.simulation.application.RunRepository;
import com.delivery.simulation.domain.engine.RunState;
import com.delivery.simulation.domain.engine.SimulationRun;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps runs in memory. Runs are short-lived and change every tick, so they are not persisted.
 * At most {@link #MAX_RUNS} are kept; when full, the oldest finished run is removed first.
 */
public class InMemoryRunRepository implements RunRepository {

    static final int MAX_RUNS = 60;

    private final Map<String, SimulationRun> runs = new LinkedHashMap<>();

    @Override
    public synchronized void save(SimulationRun run) {
        runs.put(run.getId(), run);
        while (runs.size() > MAX_RUNS) {
            String evict = runs.values().stream()
                    .filter(r -> r.getState() == RunState.FINISHED)
                    .map(SimulationRun::getId)
                    .findFirst()
                    .orElse(runs.keySet().iterator().next());
            runs.remove(evict);
        }
    }

    @Override
    public synchronized Optional<SimulationRun> findById(String id) {
        return Optional.ofNullable(runs.get(id));
    }

    @Override
    public synchronized Collection<SimulationRun> findAll() {
        return List.copyOf(runs.values());
    }
}
