package com.delivery.orders.application;

import com.delivery.orders.domain.event.OrderEventPublisher;
import com.delivery.orders.domain.event.OrderStatusChangedEvent;
import com.delivery.orders.domain.factory.OrderCreators;
import com.delivery.orders.domain.model.Order;
import com.delivery.orders.domain.model.OrderDraft;
import com.delivery.orders.domain.model.OrderStatus;
import com.delivery.orders.domain.model.OrderType;
import com.delivery.orders.domain.model.StatusChange;
import com.delivery.orders.domain.pricing.PricingService;

import java.util.List;
import java.util.UUID;

/**
 * Application layer: the order use cases. Coordinates the factory, pricing, the state machine,
 * persistence and event publication. Contains no business rules itself.
 */
public class OrderApplicationService {

    private final OrderCreators creators;
    private final PricingService pricing;
    private final OrderRepository repository;
    private final OrderEventPublisher publisher;

    public OrderApplicationService(OrderCreators creators, PricingService pricing,
                                   OrderRepository repository, OrderEventPublisher publisher) {
        this.creators = creators;
        this.pricing = pricing;
        this.repository = repository;
        this.publisher = publisher;
    }

    public Order create(OrderType type, OrderDraft draft) {
        Order order = creators.forType(type).create(UUID.randomUUID().toString(), draft);
        pricing.applyTo(order);
        Order saved = repository.save(order);
        publisher.publish(OrderStatusChangedEvent.of(saved,
                new StatusChange(null, OrderStatus.CREATED, draft.createdAtMinute())));
        return saved;
    }

    /**
     * Applies a lifecycle action. Throws InvalidTransitionException if the current state
     * does not allow it (mapped to HTTP 409 by the API layer).
     */
    public Order apply(String orderId, OrderAction action, int minute, String courierId, Double costMdl) {
        Order order = get(orderId);
        switch (action) {
            case ASSIGN -> order.assign(courierId, minute);
            case PICK_UP -> order.pickUp(minute);
            case START_TRANSIT -> order.startTransit(minute);
            case DELIVER -> order.deliver(minute, costMdl == null ? 0.0 : costMdl);
            case CANCEL -> order.cancel(minute);
        }
        List<StatusChange> changes = order.drainChanges();
        Order saved = repository.save(order);
        changes.forEach(change -> publisher.publish(OrderStatusChangedEvent.of(saved, change)));
        return saved;
    }

    public Order get(String orderId) {
        return repository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    public List<Order> findByRun(String runId) {
        return repository.findByRunId(runId);
    }
}
