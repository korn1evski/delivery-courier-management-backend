package com.delivery.statistics.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventLogJpaRepository extends JpaRepository<EventLogEntity, Long> {
    List<EventLogEntity> findByRunIdOrderByMinuteAscIdAsc(String runId);
}
