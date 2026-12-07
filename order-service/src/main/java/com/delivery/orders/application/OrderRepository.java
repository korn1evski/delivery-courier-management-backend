package com.delivery.orders.application;

import com.delivery.orders.domain.model.Order;

import java.util.List;
import java.util.Optional;

/** Port implemented by the infrastructure layer (JPA). */
public interface OrderRepository {
    Order save(Order order);
    Optional<Order> findById(String id);
    List<Order> findByRunId(String runId);
}
