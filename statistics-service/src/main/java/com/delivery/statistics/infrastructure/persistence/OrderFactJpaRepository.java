package com.delivery.statistics.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderFactJpaRepository extends JpaRepository<OrderFactEntity, String> {
    List<OrderFactEntity> findByRunId(String runId);
    List<OrderFactEntity> findByComparisonId(String comparisonId);
}
