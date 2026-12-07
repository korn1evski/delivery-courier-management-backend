package com.delivery.orders.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderJpaRepository extends JpaRepository<OrderEntity, String> {
    List<OrderEntity> findByRunIdOrderByCreatedAtMinuteAsc(String runId);
}
