package com.delivery.simulation.domain.engine;

import com.delivery.simulation.domain.dispatch.CostEstimator;
import com.delivery.simulation.domain.dispatch.DispatchDecision;
import com.delivery.simulation.domain.dispatch.DispatchContext;
import com.delivery.simulation.domain.dispatch.DispatchStrategy;
import com.delivery.simulation.domain.dispatch.StrategyType;
import com.delivery.simulation.domain.dispatch.eligibility.EligibilityHandler;
import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.OrderKind;
import com.delivery.simulation.domain.model.OrderSpec;
import com.delivery.simulation.domain.model.Point;
import com.delivery.simulation.domain.model.VehicleType;
import com.delivery.simulation.domain.model.Scenario;
import com.delivery.simulation.domain.model.SimOrder;
import com.delivery.simulation.domain.model.SimOrderStatus;
import com.delivery.simulation.domain.routing.RoutingService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One simulation run: a private copy of a scenario, one dispatch strategy and a virtual clock.
 * Each {@link #tick()} advances virtual time by one minute:
 * release new orders → dispatch waiting orders → move couriers and progress deliveries.
 */
public class SimulationRun {

    private static final int MAX_LOG_EVENTS = 2000;

    private final String id;
    private final String comparisonId;
    private final Scenario scenario;
    private final DispatchStrategy strategy;
    private final RoutingService routing;
    private final CostEstimator costEstimator;
    private final EligibilityHandler eligibility;
    private final OrderGateway orderGateway;

    private final Map<String, Courier> couriers = new LinkedHashMap<>();
    private final Map<String, SimOrder> orders = new LinkedHashMap<>();
    private final List<SimulationEvent> events = new ArrayList<>();
    private final List<String> commandHistory = new ArrayList<>();

    private RunState state = RunState.CREATED;
    private int clock = 0;
    private int nextSpecIndex = 0;
    /** Status changes accepted by order-service (creations included); statistics should receive the same number. */
    private int orderEventsSent = 0;
    /** Virtual minutes simulated per real-time tick (1x, 2x, 4x or 8x). */
    private int speed = 1;
    private int placedOrders = 0;

    public SimulationRun(String id, String comparisonId, Scenario scenario, DispatchStrategy strategy,
                         RoutingService routing, EligibilityHandler eligibility, OrderGateway orderGateway) {
        this.id = id;
        this.comparisonId = comparisonId;
        this.scenario = scenario;
        this.strategy = strategy;
        this.routing = routing;
        this.costEstimator = new CostEstimator(routing);
        this.eligibility = eligibility;
        this.orderGateway = orderGateway;
        for (Courier c : scenario.getCouriers()) {
            couriers.put(c.getId(), c);
        }
    }

    // ---- Run controls (called by Command objects) ----

    public void start() {
        requireState(RunState.CREATED, "start");
        state = RunState.RUNNING;
        log("RUN", "Simulation started with strategy " + strategy.type());
    }

    public void pause() {
        requireState(RunState.RUNNING, "pause");
        state = RunState.PAUSED;
        log("RUN", "Simulation paused");
    }

    public void resume() {
        requireState(RunState.PAUSED, "resume");
        state = RunState.RUNNING;
        log("RUN", "Simulation resumed");
    }

    /** Advances a paused or not-yet-started run by a number of virtual minutes. */
    public void step(int minutes) {
        if (state == RunState.RUNNING || state == RunState.FINISHED) {
            throw new IllegalStateException("Step is only allowed when the run is created or paused (current: " + state + ")");
        }
        if (state == RunState.CREATED) {
            state = RunState.PAUSED;
            log("RUN", "Simulation started in step mode with strategy " + strategy.type());
        }
        for (int i = 0; i < minutes && state != RunState.FINISHED; i++) {
            tick();
        }
    }

    public void setSpeed(int speed) {
        if (speed != 1 && speed != 2 && speed != 4 && speed != 8) {
            throw new IllegalArgumentException("Speed must be 1, 2, 4 or 8");
        }
        if (state == RunState.FINISHED) {
            throw new IllegalStateException("Run is already finished");
        }
        this.speed = speed;
        log("RUN", "Speed set to " + speed + "x");
    }

    /**
     * Adds an order placed by the user at the current virtual minute. order-service validates it
     * (Factory Method rules per order type); an invalid order throws IllegalArgumentException.
     */
    public SimOrder placeOrder(OrderKind kind, Point pickup, Point dropoff, double weightKg, boolean express) {
        if (state == RunState.FINISHED) {
            throw new IllegalStateException("Cannot place an order in a finished run");
        }
        requireOnGrid(pickup, "pickup");
        requireOnGrid(dropoff, "drop-off");
        if (pickup.sameAs(dropoff)) {
            throw new IllegalArgumentException("Pickup and drop-off must be different places");
        }
        OrderSpec spec = new OrderSpec("P" + (placedOrders + 1), kind, pickup, dropoff, weightKg, clock, express, false);
        double routeKm = routing.distanceKm(pickup, dropoff);
        String externalId = orderGateway.createOrder(runInfo(), spec, routeKm, clock);
        placedOrders++;
        SimOrder order = new SimOrder(spec, externalId);
        orders.put(spec.id(), order);
        orderEventsSent++;
        log("ORDER_PLACED", spec.id() + " (" + kind + ", " + weightKg + " kg) placed by the user");
        return order;
    }

    /** Adds a courier to the run at an intersection. It becomes available for dispatch at once. */
    public Courier hireCourier(VehicleType vehicle, Point position) {
        if (state == RunState.FINISHED) {
            throw new IllegalStateException("Cannot hire a courier in a finished run");
        }
        requireOnGrid(position, "starting");
        if (couriers.size() >= 30) {
            throw new IllegalArgumentException("A run can have at most 30 couriers");
        }
        String id = "C" + (couriers.size() + 1);
        Courier courier = new Courier(id, "New courier " + (couriers.size() + 1), vehicle, position);
        couriers.put(id, courier);
        log("COURIER_HIRED", id + " (" + vehicle + ") hired at " + (int) position.x() + "," + (int) position.y());
        return courier;
    }

    private void requireOnGrid(Point p, String name) {
        int n = scenario.getGridSize();
        boolean integer = p.x() == Math.rint(p.x()) && p.y() == Math.rint(p.y());
        if (!integer || p.x() < 0 || p.y() < 0 || p.x() >= n || p.y() >= n) {
            throw new IllegalArgumentException("The " + name + " point must be an intersection inside the " + n + "x" + n + " grid");
        }
    }

    /**
     * Called when a tick failed because another service did not answer. The run is paused so it
     * can be resumed once the service is back, instead of continuing with a half-applied minute.
     */
    public void pauseAfterFailure(String reason) {
        if (state == RunState.RUNNING) {
            state = RunState.PAUSED;
        }
        log("ERROR", "Paused: " + reason + ". Press Resume when the service is back.");
    }

    public void stop() {
        if (state == RunState.FINISHED) {
            throw new IllegalStateException("Run is already finished");
        }
        finish("stopped by user");
    }

    /** Runs to the end without waiting for real time (used for strategy comparisons). */
    public void runToCompletion() {
        if (state == RunState.CREATED) {
            start();
        }
        while (state != RunState.FINISHED) {
            tick();
        }
    }

    public void recordCommand(String description) {
        commandHistory.add("t=" + clock + " " + description);
    }

    // ---- Simulation step ----

    public void tick() {
        if (state == RunState.FINISHED) {
            return;
        }
        releaseNewOrders();
        dispatchWaitingOrders();
        moveCouriers();
        clock++;

        if (allOrdersDone()) {
            finish("all orders completed");
        } else if (clock >= scenario.getDurationMinutes()) {
            finish("simulation time is over");
        }
    }

    private void releaseNewOrders() {
        List<OrderSpec> specs = scenario.getOrderSpecs();
        while (nextSpecIndex < specs.size() && specs.get(nextSpecIndex).createdAtMinute() <= clock) {
            OrderSpec spec = specs.get(nextSpecIndex);
            double routeKm = routing.distanceKm(spec.pickup(), spec.dropoff());
            // Only count the order as released once order-service has accepted it, so a failure
            // here retries the same order on the next tick instead of losing it.
            String externalId;
            try {
                externalId = orderGateway.createOrder(runInfo(), spec, routeKm, clock);
            } catch (IllegalArgumentException rejected) {
                // order-service answered and refused this order: skip it, retrying would not help.
                nextSpecIndex++;
                log("ORDER_REJECTED", spec.id() + " refused by order-service: " + rejected.getMessage());
                continue;
            }
            nextSpecIndex++;
            orders.put(spec.id(), new SimOrder(spec, externalId));
            orderEventsSent++;
            log("ORDER_CREATED", spec.id() + " (" + spec.kind() + ", " + spec.weightKg() + " kg) created");
        }
    }

    private void dispatchWaitingOrders() {
        DispatchContext ctx = new DispatchContext(routing, costEstimator, clock);
        for (SimOrder order : orders.values()) {
            if (order.getStatus() != SimOrderStatus.CREATED) {
                continue;
            }
            List<DispatchDecision.EligibilityStep> trace = new ArrayList<>();
            List<Courier> eligible = eligibility.filter(order.getSpec(), List.copyOf(couriers.values()), ctx, trace);
            if (eligible.isEmpty()) {
                continue;
            }
            Optional<Courier> chosen = strategy.select(order.getSpec(), eligible, ctx);
            if (chosen.isEmpty()) {
                continue;
            }
            Courier courier = chosen.get();
            List<DispatchDecision.CandidateScore> scores = eligible.stream()
                    .map(c -> new DispatchDecision.CandidateScore(c.getId(),
                            Math.round(strategy.score(c, order.getSpec(), ctx) * 100.0) / 100.0))
                    .toList();
            if (orderGateway.apply(order.getExternalId(), OrderAction.ASSIGN, clock, courier.getId(), null)) {
                orderEventsSent++;
                courier.assign(order.getId());
                order.markAssigned(courier.getId(), clock);
                order.recordDispatch(new DispatchDecision(clock, strategy.type().name(), trace,
                        strategy.scoreLabel(), scores, courier.getId()));
                log("DISPATCH", order.getId() + ": " + couriers.size() + " couriers → " + eligible.size()
                        + " eligible → " + strategy.type() + " chose " + courier.getId());
                log("ORDER_ASSIGNED", order.getId() + " assigned to " + courier.getId() + " (" + courier.getVehicle() + ")");
            } else {
                order.markCancelled();
                log("ORDER_REJECTED", order.getId() + " could not be assigned (cancelled in order-service)");
            }
        }
    }

    private void moveCouriers() {
        for (Courier courier : couriers.values()) {
            if (courier.isAvailable()) {
                continue;
            }
            SimOrder order = orders.get(courier.getCurrentOrderId());
            double cellsPerMinute = courier.getVehicle().kmPerMinute() / routing.cellSizeKm();

            switch (order.getStatus()) {
                case ASSIGNED -> {
                    move(courier, order, order.getSpec().pickup(), cellsPerMinute);
                    if (courier.getPosition().sameAs(order.getSpec().pickup())) {
                        if (transition(courier, order, OrderAction.PICK_UP, null)) {
                            order.markPickedUp(clock);
                            log("ORDER_PICKED_UP", order.getId() + " picked up by " + courier.getId());
                        }
                    }
                }
                case PICKED_UP -> {
                    if (transition(courier, order, OrderAction.START_TRANSIT, null)) {
                        order.markInTransit();
                        log("ORDER_IN_TRANSIT", order.getId() + " in transit");
                        move(courier, order, order.getSpec().dropoff(), cellsPerMinute);
                    }
                }
                case IN_TRANSIT -> {
                    move(courier, order, order.getSpec().dropoff(), cellsPerMinute);
                    if (courier.getPosition().sameAs(order.getSpec().dropoff())) {
                        double cost = costEstimator.actualCost(courier.getVehicle(), order.getKm());
                        if (transition(courier, order, OrderAction.DELIVER, cost)) {
                            order.markDelivered(clock, cost);
                            courier.completeDelivery();
                            log("ORDER_DELIVERED", order.getId() + " delivered by " + courier.getId()
                                    + " in " + order.deliveryMinutes() + " min, cost " + cost + " MDL");
                        }
                    }
                }
                default -> courier.release();
            }
        }
    }

    private void move(Courier courier, SimOrder order, Point target, double cells) {
        double moved = courier.moveTowards(target, cells);
        double km = moved * routing.cellSizeKm();
        courier.addKm(km);
        order.addKm(km);
    }

    /** Applies a transition in order-service; if rejected, the order was cancelled meanwhile. */
    private boolean transition(Courier courier, SimOrder order, OrderAction action, Double cost) {
        if (orderGateway.apply(order.getExternalId(), action, clock, courier.getId(), cost)) {
            orderEventsSent++;
            return true;
        }
        order.markCancelled();
        courier.release();
        log("ORDER_REJECTED", order.getId() + " " + action + " rejected; courier " + courier.getId() + " released");
        return false;
    }

    /** User cancellation. order-service's State pattern decides whether it is allowed. */
    public boolean cancelOrder(String simOrderId) {
        SimOrder order = orders.get(simOrderId);
        if (order == null || order.getStatus().isTerminal()) {
            return false;
        }
        boolean accepted = orderGateway.apply(order.getExternalId(), OrderAction.CANCEL, clock, order.getCourierId(), null);
        if (accepted) {
            orderEventsSent++;
        } else {
            log("CANCEL_REJECTED", order.getId() + " cannot be cancelled in status " + order.getStatus());
            return false;
        }
        if (order.getCourierId() != null) {
            Courier courier = couriers.get(order.getCourierId());
            if (simOrderId.equals(courier.getCurrentOrderId())) {
                courier.release();
            }
        }
        order.markCancelled();
        log("ORDER_CANCELLED", order.getId() + " cancelled");
        return true;
    }

    private boolean allOrdersDone() {
        return nextSpecIndex == scenario.getOrderSpecs().size()
                && orders.values().stream().allMatch(o -> o.getStatus().isTerminal());
    }

    private void finish(String reason) {
        state = RunState.FINISHED;
        log("RUN", "Simulation finished: " + reason);
    }

    private void requireState(RunState expected, String action) {
        if (state != expected) {
            throw new IllegalStateException("Cannot " + action + " a run in state " + state);
        }
    }

    private void log(String type, String message) {
        if (events.size() < MAX_LOG_EVENTS) {
            events.add(new SimulationEvent(clock, type, message));
        }
    }

    private OrderGateway.RunInfo runInfo() {
        return new OrderGateway.RunInfo(id, comparisonId, strategy.type().name());
    }

    // ---- Read access ----

    public String getId() { return id; }
    public String getComparisonId() { return comparisonId; }
    public Scenario getScenario() { return scenario; }
    public StrategyType getStrategyType() { return strategy.type(); }
    public RunState getState() { return state; }
    public int getClock() { return clock; }
    public int getOrderEventsSent() { return orderEventsSent; }
    public int getSpeed() { return speed; }
    public int getTotalOrders() { return scenario.getOrderSpecs().size() + placedOrders; }
    public List<Courier> getCouriers() { return List.copyOf(couriers.values()); }
    public List<SimOrder> getOrders() { return List.copyOf(orders.values()); }
    public List<SimulationEvent> getEvents() { return Collections.unmodifiableList(events); }
    public List<String> getCommandHistory() { return Collections.unmodifiableList(commandHistory); }
    public String getRoutingName() { return routing.name(); }
}
