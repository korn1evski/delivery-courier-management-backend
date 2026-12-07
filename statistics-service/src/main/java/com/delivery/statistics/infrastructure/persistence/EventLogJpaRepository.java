package com.delivery.statistics.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EventLogJpaRepository extends JpaRepository<EventLogEntity, Long> {

    List<EventLogEntity> findByRunIdOrderByMinuteAscIdAsc(String runId);

    /** An order reaches each status at most once, so (order, status) identifies an event. */
    boolean existsByOrderIdAndToStatus(String orderId, String toStatus);

    long countByRunId(String runId);

    @Query("select e.runId, e.strategy, count(e) from EventLogEntity e "
            + "where e.comparisonId = :comparisonId group by e.runId, e.strategy")
    List<Object[]> countByRunForComparison(@Param("comparisonId") String comparisonId);
}
