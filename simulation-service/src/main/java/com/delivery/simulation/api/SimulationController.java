package com.delivery.simulation.api;

import com.delivery.simulation.api.dto.SimulationDtos.CancelResponse;
import com.delivery.simulation.api.dto.SimulationDtos.CommandRequest;
import com.delivery.simulation.api.dto.SimulationDtos.CompareRequest;
import com.delivery.simulation.api.dto.SimulationDtos.ConfigRequest;
import com.delivery.simulation.api.dto.SimulationDtos.RunSnapshot;
import com.delivery.simulation.application.ComparisonResult;
import com.delivery.simulation.application.SimulationFacade;
import com.delivery.simulation.domain.engine.RunSummary;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Presentation layer: translates HTTP to facade calls. Contains no business logic. */
@RestController
@RequestMapping("/api/simulations")
public class SimulationController {

    private final SimulationFacade facade;

    public SimulationController(SimulationFacade facade) {
        this.facade = facade;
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
        var run = facade.execute(runId, request.type(), request.minutes());
        synchronized (run) {
            return RunSnapshot.of(run);
        }
    }

    @PostMapping("/{runId}/orders/{orderId}/cancel")
    public CancelResponse cancel(@PathVariable String runId, @PathVariable String orderId) {
        return new CancelResponse(orderId, facade.cancelOrder(runId, orderId));
    }

    @PostMapping("/comparisons")
    public ComparisonResult compare(@Valid @RequestBody CompareRequest request) {
        return facade.compare(request.config().toConfig(), request.strategies());
    }
}
