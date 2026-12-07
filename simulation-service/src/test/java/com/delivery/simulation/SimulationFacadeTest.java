package com.delivery.simulation;

import com.delivery.simulation.application.ComparisonResult;
import com.delivery.simulation.application.RunRepository;
import com.delivery.simulation.application.SimulationConfig;
import com.delivery.simulation.application.SimulationFacade;
import com.delivery.simulation.domain.command.Commands;
import com.delivery.simulation.domain.dispatch.StrategyType;
import com.delivery.simulation.domain.engine.OrderAction;
import com.delivery.simulation.domain.engine.OrderGateway;
import com.delivery.simulation.domain.engine.RunState;
import com.delivery.simulation.domain.engine.RunSummary;
import com.delivery.simulation.domain.engine.SimulationRun;
import com.delivery.simulation.domain.model.OrderSpec;
import com.delivery.simulation.domain.model.Scenario;
import com.delivery.simulation.domain.model.ScenarioBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationFacadeTest {

    /** Stands in for order-service with the same lifecycle rules. */
    static class FakeOrderGateway implements OrderGateway {
        private final Map<String, String> status = new HashMap<>();
        private int seq;

        @Override
        public String createOrder(RunInfo run, OrderSpec spec, double routeKm, int minute) {
            String id = "ext-" + (++seq);
            status.put(id, "CREATED");
            return id;
        }

        @Override
        public boolean apply(String id, OrderAction action, int minute, String courierId, Double costMdl) {
            String current = status.get(id);
            String next = switch (action) {
                case ASSIGN -> current.equals("CREATED") ? "ASSIGNED" : null;
                case PICK_UP -> current.equals("ASSIGNED") ? "PICKED_UP" : null;
                case START_TRANSIT -> current.equals("PICKED_UP") ? "IN_TRANSIT" : null;
                case DELIVER -> current.equals("IN_TRANSIT") ? "DELIVERED" : null;
                case CANCEL -> current.equals("CREATED") || current.equals("ASSIGNED") ? "CANCELLED" : null;
            };
            if (next == null) return false;
            status.put(id, next);
            return true;
        }
    }

    static class MemoryRuns implements RunRepository {
        private final Map<String, SimulationRun> runs = new LinkedHashMap<>();
        public void save(SimulationRun run) { runs.put(run.getId(), run); }
        public Optional<SimulationRun> findById(String id) { return Optional.ofNullable(runs.get(id)); }
        public Collection<SimulationRun> findAll() { return runs.values(); }
    }

    private SimulationFacade facade;
    private final SimulationConfig config = new SimulationConfig(20, 5, 240, 42L, 20, null, null);

    @BeforeEach
    void setUp() {
        facade = new SimulationFacade(new MemoryRuns(), new FakeOrderGateway());
    }

    @Test
    void sameSeedGivesIdenticalComparisons() {
        ComparisonResult first = facade.compare(config, null);
        ComparisonResult second = facade.compare(config, null);
        assertEquals(keys(first.runs()), keys(second.runs()));
    }

    @Test
    void eachStrategyWinsItsOwnMetric() {
        Map<String, RunSummary> byStrategy = new HashMap<>();
        facade.compare(config, null).runs().forEach(r -> byStrategy.put(r.strategy(), r));
        RunSummary nearest = byStrategy.get("NEAREST");
        RunSummary cheapest = byStrategy.get("LOWEST_COST");
        assertTrue(nearest.averageDeliveryMinutes() <= cheapest.averageDeliveryMinutes());
        assertTrue(cheapest.totalCostMdl() <= nearest.totalCostMdl());
        assertEquals(20, nearest.delivered());
    }

    @Test
    void prototypeCopyIsIndependent() {
        Scenario base = new ScenarioBuilder().seed(1).build();
        Scenario copy = base.copy();
        assertNotSame(base.getCouriers().get(0), copy.getCouriers().get(0));
        copy.getCouriers().get(0).assign("X");
        assertTrue(base.getCouriers().get(0).isAvailable());
    }

    @Test
    void commandsFollowRunState() {
        SimulationRun run = facade.createRun(new SimulationConfig(10, 3, 120, 7L, 20, StrategyType.LEAST_LOADED, null));
        facade.execute(run.getId(), Commands.Type.STEP, 10);
        assertEquals(RunState.PAUSED, run.getState());
        assertThrows(IllegalStateException.class, () -> facade.execute(run.getId(), Commands.Type.PAUSE, null));
        facade.execute(run.getId(), Commands.Type.STOP, null);
        assertEquals(RunState.FINISHED, run.getState());
        assertEquals(List.of("t=10 STEP 10", "t=10 STOP"), run.getCommandHistory());
    }

    private static List<String> keys(List<RunSummary> runs) {
        return runs.stream()
                .map(r -> r.strategy() + r.delivered() + r.averageDeliveryMinutes() + r.totalCostMdl() + r.workloadByCourier())
                .toList();
    }
}
