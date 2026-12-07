package com.delivery.orders.infrastructure.persistence;

import com.delivery.orders.application.OrderRepository;
import com.delivery.orders.domain.factory.OrderCreators;
import com.delivery.orders.domain.model.Order;
import com.delivery.orders.domain.model.OrderDraft;

import java.util.List;
import java.util.Optional;

/** Maps between the domain Order and the JPA entity. Uses the same creators to rebuild the right subclass. */
public class JpaOrderRepositoryAdapter implements OrderRepository {

    private final OrderJpaRepository jpa;
    private final OrderCreators creators;

    public JpaOrderRepositoryAdapter(OrderJpaRepository jpa, OrderCreators creators) {
        this.jpa = jpa;
        this.creators = creators;
    }

    @Override
    public Order save(Order order) {
        jpa.save(toEntity(order));
        return order;
    }

    @Override
    public Optional<Order> findById(String id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public List<Order> findByRunId(String runId) {
        return jpa.findByRunIdOrderByCreatedAtMinuteAsc(runId).stream().map(this::toDomain).toList();
    }

    private OrderEntity toEntity(Order o) {
        OrderDraft d = o.getDraft();
        OrderEntity e = new OrderEntity();
        e.id = o.getId();
        e.runId = d.runId();
        e.comparisonId = d.comparisonId();
        e.strategy = d.strategy();
        e.simulationOrderId = d.simulationOrderId();
        e.type = o.type();
        e.status = o.getStatus();
        e.weightKg = d.weightKg();
        e.pickupX = d.pickupX();
        e.pickupY = d.pickupY();
        e.dropoffX = d.dropoffX();
        e.dropoffY = d.dropoffY();
        e.routeKm = d.routeKm();
        e.express = d.express();
        e.insured = d.insured();
        e.createdAtMinute = d.createdAtMinute();
        e.assignedAt = o.getAssignedAt();
        e.pickedUpAt = o.getPickedUpAt();
        e.deliveredAt = o.getDeliveredAt();
        e.cancelledAt = o.getCancelledAt();
        e.courierId = o.getCourierId();
        e.deliveryCostMdl = o.getDeliveryCostMdl();
        e.customerPriceMdl = o.getCustomerPriceMdl();
        e.priceBreakdown = o.getPriceBreakdown();
        return e;
    }

    private Order toDomain(OrderEntity e) {
        OrderDraft draft = new OrderDraft(e.runId, e.comparisonId, e.strategy, e.simulationOrderId, e.weightKg,
                e.pickupX, e.pickupY, e.dropoffX, e.dropoffY, e.routeKm, e.express, e.insured, e.createdAtMinute);
        Order order = creators.forType(e.type).rebuild(e.id, draft);
        order.restore(e.status, e.courierId, e.assignedAt, e.pickedUpAt, e.deliveredAt, e.cancelledAt,
                e.deliveryCostMdl, e.customerPriceMdl, e.priceBreakdown);
        return order;
    }
}
