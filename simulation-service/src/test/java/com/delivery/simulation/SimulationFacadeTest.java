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
import com.delivery.simulation.domain.model.OrderKind;
import com.delivery.simulation.domain.model.OrderSpec;
import com.delivery.simulation.domain.model.Point;
import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.VehicleType;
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
            if (spec.kind() == OrderKind.FOOD && spec.weightKg() > 5) {
                throw new IllegalArgumentException("Food orders cannot exceed 5 kg");
            }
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

    /** order-service that is down for the first few calls, like during a restart. */
    static class FlakyOrderGateway extends FakeOrderGateway {
        int failuresLeft = 1;

        @Override
        public String createOrder(RunInfo run, OrderSpec spec, double routeKm, int minute) {
            if (failuresLeft > 0) {
                failuresLeft--;
                throw new IllegalStateException("order-service unavailable");
            }
            return super.createOrder(run, spec, routeKm, minute);
        }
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

    @Test
    void speedCommandAdvancesSeveralMinutesPerTick() {
        SimulationRun run = facade.createRun(config);
        facade.execute(run.getId(), Commands.Type.START, null);
        facade.execute(run.getId(), Commands.Type.SPEED, null, 4);
        facade.tickRunningRuns();
        assertEquals(4, run.getClock());
        assertThrows(IllegalArgumentException.class, () -> facade.execute(run.getId(), Commands.Type.SPEED, null, 3));
    }

    @Test
    void placedOrderIsDispatchedAndDelivered() {
        SimulationRun run = facade.createRun(new SimulationConfig(1, 2, 240, 3L, 20, StrategyType.NEAREST, null));
        facade.execute(run.getId(), Commands.Type.STEP, 1);
        facade.placeOrder(run.getId(), OrderKind.PARCEL, new Point(2, 2), new Point(6, 9), 3.0, true);
        assertEquals(2, run.getTotalOrders());
        facade.execute(run.getId(), Commands.Type.STEP, 200);
        var placed = run.getOrders().stream().filter(o -> o.getId().equals("P1")).findFirst().orElseThrow();
        assertEquals("DELIVERED", placed.getStatus().name());
    }

    @Test
    void invalidPlacedOrderIsRejected() {
        SimulationRun run = facade.createRun(config);
        assertThrows(IllegalArgumentException.class,
                () -> facade.placeOrder(run.getId(), OrderKind.FOOD, new Point(1, 1), new Point(3, 3), 7.0, false));
        assertThrows(IllegalArgumentException.class,
                () -> facade.placeOrder(run.getId(), OrderKind.PARCEL, new Point(1, 1), new Point(30, 3), 2.0, false));
        assertEquals(20, run.getTotalOrders());
    }

    @Test
    void hiredCourierTakesWork() {
        SimulationRun run = facade.createRun(new SimulationConfig(6, 1, 240, 5L, 20, StrategyType.LEAST_LOADED, null));
        facade.hireCourier(run.getId(), VehicleType.CAR, new Point(10, 10));
        assertEquals(2, run.getCouriers().size());
        facade.execute(run.getId(), Commands.Type.STEP, 239);
        var hired = run.getCouriers().stream().filter(c -> c.getId().equals("C2")).findFirst().orElseThrow();
        assertTrue(hired.getCompletedDeliveries() > 0, "The hired courier should deliver orders");
        assertThrows(IllegalStateException.class, () -> facade.hireCourier(run.getId(), VehicleType.BICYCLE, new Point(1, 1)));
    }

    @Test
    void dispatchDecisionExplainsTheChoice() {
        SimulationRun run = facade.createRun(new SimulationConfig(10, 5, 240, 42L, 20, StrategyType.LOWEST_COST, null));
        facade.execute(run.getId(), Commands.Type.STEP, 60);
        var assigned = run.getOrders().stream().filter(o -> o.getDispatchDecision() != null).findFirst().orElseThrow();
        var decision = assigned.getDispatchDecision();
        assertEquals(3, decision.steps().size());
        assertEquals(5, decision.steps().get(0).before().size());
        assertEquals(assigned.getCourierId(), decision.chosenCourierId());
        double best = decision.scores().stream().mapToDouble(s -> s.score()).min().orElseThrow();
        double chosen = decision.scores().stream().filter(s -> s.courierId().equals(decision.chosenCourierId()))
                .findFirst().orElseThrow().score();
        assertEquals(best, chosen, 1e-9);
    }

    @Test
    void couriersNeverCutAcrossBlocks() {
        // A courier released in the middle of a vertical street, then sent somewhere else.
        Courier courier = new Courier("C9", "Test", VehicleType.CAR, new Point(4, 6.5));
        Point target = new Point(9, 2);
        while (!courier.getPosition().sameAs(target)) {
            courier.moveTowards(target, 0.3);
            Point p = courier.getPosition();
            boolean onStreet = Math.abs(p.x() - Math.rint(p.x())) < 1e-9 || Math.abs(p.y() - Math.rint(p.y())) < 1e-9;
            assertTrue(onStreet, "Courier left the streets at " + p);
        }
    }

    private static List<String> keys(List<RunSummary> runs) {
        return runs.stream()
                .map(r -> r.strategy() + r.delivered() + r.averageDeliveryMinutes() + r.totalCostMdl() + r.workloadByCourier())
                .toList();
    }
    @Test
    void outageInOrderServicePausesTheRunWithoutLosingOrders() {
        FlakyOrderGateway gateway = new FlakyOrderGateway();
        SimulationFacade flaky = new SimulationFacade(new MemoryRuns(), gateway);
        SimulationRun run = flaky.createRun(config);
        flaky.execute(run.getId(), Commands.Type.START, null);
        for (int i = 0; i < 30 && run.getState() == RunState.RUNNING; i++) {
            flaky.tickRunningRuns();
        }
        assertEquals(RunState.PAUSED, run.getState());

        flaky.execute(run.getId(), Commands.Type.RESUME, null);
        while (run.getState() == RunState.RUNNING) {
            flaky.tickRunningRuns();
        }
        RunSummary summary = RunSummary.of(run);
        assertEquals(20, summary.totalOrders());
        assertEquals(20, summary.delivered());
    }

    @Test
    void repositoryForgetsOldestFinishedRunsFirst() {
        var repo = new com.delivery.simulation.infrastructure.persistence.InMemoryRunRepository();
        SimulationFacade limited = new SimulationFacade(repo, new FakeOrderGateway());
        SimulationRun active = limited.createRun(config);
        for (int i = 0; i < 70; i++) {
            SimulationRun r = limited.createRun(config);
            limited.execute(r.getId(), Commands.Type.STOP, null);
        }
        assertTrue(repo.findAll().size() <= 60);
        assertTrue(repo.findById(active.getId()).isPresent());
    }
}
