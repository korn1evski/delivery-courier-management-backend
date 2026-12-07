package com.delivery.orders.api;

import com.delivery.orders.api.OrderDtos.ActionRequest;
import com.delivery.orders.api.OrderDtos.CreateOrderRequest;
import com.delivery.orders.api.OrderDtos.HistoryResponse;
import com.delivery.orders.api.OrderDtos.OrderResponse;
import com.delivery.orders.application.OrderApplicationService;
import com.delivery.orders.infrastructure.persistence.OrderHistoryJpaRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderApplicationService orders;
    private final OrderHistoryJpaRepository history;

    public OrderController(OrderApplicationService orders, OrderHistoryJpaRepository history) {
        this.orders = orders;
        this.history = history;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@Valid @RequestBody CreateOrderRequest request) {
        return OrderResponse.of(orders.create(request.type(), request.toDraft()));
    }

    /** Returns 409 Conflict if the order's current state does not allow the action. */
    @PostMapping("/{id}/actions")
    public OrderResponse apply(@PathVariable String id, @Valid @RequestBody ActionRequest request) {
        return OrderResponse.of(orders.apply(id, request.action(), request.minute(), request.courierId(), request.costMdl()));
    }

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable String id) {
        return OrderResponse.of(orders.get(id));
    }

    @GetMapping
    public List<OrderResponse> byRun(@RequestParam String runId) {
        return orders.findByRun(runId).stream().map(OrderResponse::of).toList();
    }

    @GetMapping("/{id}/history")
    public List<HistoryResponse> history(@PathVariable String id) {
        orders.get(id);
        return history.findByOrderIdOrderByIdAsc(id).stream().map(HistoryResponse::of).toList();
    }
}
