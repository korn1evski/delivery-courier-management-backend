package com.delivery.statistics.application;

import com.delivery.statistics.domain.event.OrderStatusChangedEvent;
import com.delivery.statistics.domain.model.OrderFact;

import java.util.List;

/** Port implemented with JPA in the infrastructure layer. */
public interface StatisticsStore {

    /**
     * Inserts or updates the order's fact and appends the event to the log.
     *
     * @return false if the same event was already recorded (RabbitMQ redelivery); nothing changes then
     */
    boolean record(OrderStatusChangedEvent event);

    List<OrderFact> factsForRun(String runId);

    List<OrderFact> factsForComparison(String comparisonId);

    List<OrderStatusChangedEvent> eventsForRun(String runId);

    long eventCountForRun(String runId);

    List<RunProgress> progressForComparison(String comparisonId);

    /** How many events statistics-service has received for one run. */
    record RunProgress(String runId, String strategy, long eventsReceived) {}
}
