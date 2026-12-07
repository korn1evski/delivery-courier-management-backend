package com.delivery.statistics.application;

import com.delivery.statistics.domain.event.OrderStatusChangedEvent;
import com.delivery.statistics.domain.model.OrderFact;

import java.util.List;

/** Port implemented with JPA in the infrastructure layer. */
public interface StatisticsStore {

    /** Inserts or updates the order's fact and appends the event to the log. */
    void record(OrderStatusChangedEvent event);

    List<OrderFact> factsForRun(String runId);

    List<OrderFact> factsForComparison(String comparisonId);

    List<OrderStatusChangedEvent> eventsForRun(String runId);
}
