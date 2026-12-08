package com.delivery.simulation.application;

import com.delivery.simulation.domain.command.Commands;
import com.delivery.simulation.domain.command.SimulationCommand;
import com.delivery.simulation.domain.dispatch.StrategyType;
import com.delivery.simulation.domain.dispatch.eligibility.EligibilityHandler;
import com.delivery.simulation.domain.engine.OrderGateway;
import com.delivery.simulation.domain.engine.RunState;
import com.delivery.simulation.domain.engine.RunSummary;
import com.delivery.simulation.domain.engine.SimulationRun;
import com.delivery.simulation.domain.model.OrderKind;
import com.delivery.simulation.domain.model.Point;
import com.delivery.simulation.domain.model.Scenario;
import com.delivery.simulation.domain.model.ScenarioBuilder;
import com.delivery.simulation.domain.model.VehicleType;
import com.delivery.simulation.domain.routing.GridDistanceCalculator;
import com.delivery.simulation.domain.routing.GridRoutingAdapter;
import com.delivery.simulation.domain.routing.MapApiRoutingAdapter;
import com.delivery.simulation.domain.routing.RoutingService;
import com.delivery.simulation.domain.routing.ThirdPartyMapClient;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * FACADE pattern.
 *
 * <p>Problem: starting a simulation involves the scenario builder, prototype copies, the routing
 * adapter, the eligibility chain, a strategy, the order gateway, the run repository and command
 * objects. If controllers coordinated all of that, the API layer would depend on the whole domain.
 *
 * <p>Solution: one simple entry point with use-case methods (create, command, compare, cancel,
 * read). Controllers call only this class. It is also the application layer of the service.
 */
public class SimulationFacade {

    private final RunRepository runs;
    private final OrderGateway orderGateway;

    public SimulationFacade(RunRepository runs, OrderGateway orderGateway) {
        this.runs = runs;
        this.orderGateway = orderGateway;
    }

    /** Creates an interactive run (not started yet). */
    public SimulationRun createRun(SimulationConfig config) {
        Scenario scenario = buildScenario(config);
        StrategyType strategy = config.strategy() == null ? StrategyType.NEAREST : config.strategy();
        SimulationRun run = newRun(scenario.copy(), strategy, null, config);
        runs.save(run);
        return run;
    }

    /** Executes start / pause / resume / step / stop as a Command object. */
    public SimulationRun execute(String runId, Commands.Type type, Integer minutes) {
        return execute(runId, type, minutes, null);
    }

    public SimulationRun execute(String runId, Commands.Type type, Integer minutes, Integer speed) {
        SimulationRun run = get(runId);
        SimulationCommand command = Commands.of(type, minutes, speed);
        synchronized (run) {
            command.execute(run);
            run.recordCommand(command.describe());
        }
        return run;
    }

    /**
     * Builds the scenario ONCE, then gives every strategy its own Prototype copy and runs it to
     * the end. Only the strategy differs between runs.
     */
    public ComparisonResult compare(SimulationConfig config, List<StrategyType> strategies) {
        List<StrategyType> selected = (strategies == null || strategies.isEmpty())
                ? List.of(StrategyType.values()) : strategies;
        Scenario base = buildScenario(config);
        String comparisonId = UUID.randomUUID().toString();

        List<RunSummary> summaries = new ArrayList<>();
        for (StrategyType strategy : selected) {
            SimulationRun run = newRun(base.copy(), strategy, comparisonId, config);
            run.runToCompletion();
            run.recordCommand("COMPARE run to completion");
            runs.save(run);
            summaries.add(RunSummary.of(run));
        }
        return new ComparisonResult(comparisonId, base.getSeed(), base.getOrderSpecs().size(),
                base.getCouriers().size(), summaries);
    }

    public boolean cancelOrder(String runId, String orderId) {
        SimulationRun run = get(runId);
        synchronized (run) {
            return run.cancelOrder(orderId);
        }
    }

    /** Lets the user add an order to a run that is not finished. */
    public SimulationRun placeOrder(String runId, OrderKind kind, Point pickup, Point dropoff, double weightKg, boolean express) {
        SimulationRun run = get(runId);
        synchronized (run) {
            run.placeOrder(kind, pickup, dropoff, weightKg, express);
        }
        return run;
    }

    /** Lets the user add a courier to a run that is not finished. */
    public SimulationRun hireCourier(String runId, VehicleType vehicle, Point position) {
        SimulationRun run = get(runId);
        synchronized (run) {
            run.hireCourier(vehicle, position);
        }
        return run;
    }

    /** Called by the real-time scheduler: each running run advances by its speed (1, 2, 4 or 8 minutes). */
    public void tickRunningRuns() {
        for (SimulationRun run : runs.findAll()) {
            synchronized (run) {
                try {
                    for (int i = 0; i < run.getSpeed() && run.getState() == RunState.RUNNING; i++) {
                        run.tick();
                    }
                } catch (RuntimeException e) {
                    // Typically order-service being down or too slow: pause this run, keep the others going.
                    run.pauseAfterFailure("order-service did not respond (" + e.getClass().getSimpleName() + ")");
                }
            }
        }
    }

    public SimulationRun get(String runId) {
        return runs.findById(runId).orElseThrow(() -> new RunNotFoundException(runId));
    }

    public List<SimulationRun> list() {
        return List.copyOf(runs.findAll());
    }

    private Scenario buildScenario(SimulationConfig c) {
        ScenarioBuilder builder = new ScenarioBuilder().id(UUID.randomUUID().toString());
        if (c.seed() != null) builder.seed(c.seed());
        if (c.orderCount() != null) builder.orderCount(c.orderCount());
        if (c.courierCount() != null) builder.courierCount(c.courierCount());
        if (c.durationMinutes() != null) builder.durationMinutes(c.durationMinutes());
        if (c.gridSize() != null) builder.gridSize(c.gridSize());
        return builder.build();
    }

    private SimulationRun newRun(Scenario scenario, StrategyType strategy, String comparisonId, SimulationConfig config) {
        return new SimulationRun(UUID.randomUUID().toString(), comparisonId, scenario, strategy.create(),
                routingFor(config, scenario), EligibilityHandler.defaultChain(), orderGateway);
    }

    private RoutingService routingFor(SimulationConfig config, Scenario scenario) {
        if (config.routingMode() == SimulationConfig.RoutingMode.MAP_API) {
            return new MapApiRoutingAdapter(new ThirdPartyMapClient(), scenario.getCellSizeKm());
        }
        return new GridRoutingAdapter(new GridDistanceCalculator(), scenario.getCellSizeKm());
    }
}
