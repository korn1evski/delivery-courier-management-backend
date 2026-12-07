package com.delivery.orders.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderHistoryJpaRepository extends JpaRepository<OrderHistoryEntity, Long> {
    List<OrderHistoryEntity> findByOrderIdOrderByIdAsc(String orderId);
}
