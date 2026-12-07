package com.delivery.simulation.api;

import com.delivery.simulation.api.dto.SimulationDtos.CancelResponse;
import com.delivery.simulation.api.dto.SimulationDtos.CommandRequest;
import com.delivery.simulation.api.dto.SimulationDtos.CompareRequest;
import com.delivery.simulation.api.dto.SimulationDtos.ConfigRequest;
import com.delivery.simulation.api.dto.SimulationDtos.HireCourierRequest;
import com.delivery.simulation.api.dto.SimulationDtos.PlaceOrderRequest;
import com.delivery.simulation.api.dto.SimulationDtos.RunSnapshot;
import com.delivery.simulation.application.ComparisonResult;
import com.delivery.simulation.application.SimulationFacade;
import com.delivery.simulation.domain.engine.RunSummary;
import com.delivery.simulation.domain.model.Point;
import com.delivery.simulation.infrastructure.streaming.RunStreamRegistry;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/** Presentation layer: translates HTTP to facade calls. Contains no business logic. */
@RestController
@RequestMapping("/api/simulations")
public class SimulationController {

    private final SimulationFacade facade;
    private final RunStreamRegistry streams;

    public SimulationController(SimulationFacade facade, RunStreamRegistry streams) {
        this.facade = facade;
        this.streams = streams;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RunSnapshot create(@Valid @RequestBody ConfigRequest request) {
        return RunSnapshot.of(facade.createRun(request.toConfig()));
    }

    @GetMapping
    public List<RunSummary> list() {
        return facade.list().stream().map(RunSummary::of).toList();
    }

    @GetMapping("/{runId}")
    public RunSnapshot get(@PathVariable String runId) {
        var run = facade.get(runId);
        synchronized (run) {
            return RunSnapshot.of(run);
        }
    }

    @PostMapping("/{runId}/commands")
    public RunSnapshot command(@PathVariable String runId, @Valid @RequestBody CommandRequest request) {
        var run = facade.execute(runId, request.type(), request.minutes(), request.speed());
        streams.broadcast(runId);
        synchronized (run) {
            return RunSnapshot.of(run);
        }
    }

    /** Places a new order in a running or paused run; order-service validates it. */
    @PostMapping("/{runId}/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public RunSnapshot placeOrder(@PathVariable String runId, @Valid @RequestBody PlaceOrderRequest request) {
        var run = facade.placeOrder(runId, request.type(), new Point(request.pickup().x(), request.pickup().y()),
                new Point(request.dropoff().x(), request.dropoff().y()), request.weightKg(), request.express());
        streams.broadcast(runId);
        synchronized (run) {
            return RunSnapshot.of(run);
        }
    }

    /** Hires a courier during a run; it is available for dispatch immediately. */
    @PostMapping("/{runId}/couriers")
    @ResponseStatus(HttpStatus.CREATED)
    public RunSnapshot hireCourier(@PathVariable String runId, @Valid @RequestBody HireCourierRequest request) {
        var run = facade.hireCourier(runId, request.vehicle(), new Point(request.position().x(), request.position().y()));
        streams.broadcast(runId);
        synchronized (run) {
            return RunSnapshot.of(run);
        }
    }

    /** Live updates: a "snapshot" event after every virtual minute and every command. */
    @GetMapping(value = "/{runId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@PathVariable String runId) {
        return streams.subscribe(runId);
    }

    @PostMapping("/{runId}/orders/{orderId}/cancel")
    public CancelResponse cancel(@PathVariable String runId, @PathVariable String orderId) {
        boolean accepted = facade.cancelOrder(runId, orderId);
        streams.broadcast(runId);
        return new CancelResponse(orderId, accepted);
    }

    @PostMapping("/comparisons")
    public ComparisonResult compare(@Valid @RequestBody CompareRequest request) {
        return facade.compare(request.config().toConfig(), request.strategies());
    }
}
