package com.delivery.statistics.infrastructure.persistence;

import com.delivery.statistics.application.StatisticsStore;
import com.delivery.statistics.domain.event.OrderStatusChangedEvent;
import com.delivery.statistics.domain.model.OrderFact;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class JpaStatisticsStore implements StatisticsStore {

    private final OrderFactJpaRepository facts;
    private final EventLogJpaRepository events;

    public JpaStatisticsStore(OrderFactJpaRepository facts, EventLogJpaRepository events) {
        this.facts = facts;
        this.events = events;
    }

    @Override
    @Transactional
    public boolean record(OrderStatusChangedEvent e) {
        if (events.existsByOrderIdAndToStatus(e.orderId(), e.toStatus())) {
            return false;
        }
        EventLogEntity log = new EventLogEntity();
        log.orderId = e.orderId();
        log.runId = e.runId();
        log.comparisonId = e.comparisonId();
        log.strategy = e.strategy();
        log.simulationOrderId = e.simulationOrderId();
        log.orderType = e.orderType();
        log.fromStatus = e.fromStatus();
        log.toStatus = e.toStatus();
        log.minute = e.minute();
        log.createdAtMinute = e.createdAtMinute();
        log.courierId = e.courierId();
        log.deliveryCostMdl = e.deliveryCostMdl();
        log.customerPriceMdl = e.customerPriceMdl();
        log.maxDeliveryMinutes = e.maxDeliveryMinutes();
        log.late = e.late();
        events.save(log);

        OrderFactEntity fact = facts.findById(e.orderId()).orElseGet(OrderFactEntity::new);
        fact.orderId = e.orderId();
        fact.runId = e.runId();
        fact.comparisonId = e.comparisonId();
        fact.strategy = e.strategy();
        fact.simulationOrderId = e.simulationOrderId();
        fact.orderType = e.orderType();
        fact.status = e.toStatus();
        fact.createdAtMinute = e.createdAtMinute();
        if ("DELIVERED".equals(e.toStatus())) {
            fact.deliveredAtMinute = e.minute();
        }
        fact.courierId = e.courierId();
        fact.deliveryCostMdl = e.deliveryCostMdl();
        fact.customerPriceMdl = e.customerPriceMdl();
        fact.late = e.late();
        facts.save(fact);
        return true;
    }

    @Override
    public List<OrderFact> factsForRun(String runId) {
        return facts.findByRunId(runId).stream().map(JpaStatisticsStore::toFact).toList();
    }

    @Override
    public List<OrderFact> factsForComparison(String comparisonId) {
        return facts.findByComparisonId(comparisonId).stream().map(JpaStatisticsStore::toFact).toList();
    }

    @Override
    public List<OrderStatusChangedEvent> eventsForRun(String runId) {
        return events.findByRunIdOrderByMinuteAscIdAsc(runId).stream()
                .map(l -> new OrderStatusChangedEvent(l.orderId, l.runId, l.comparisonId, l.strategy,
                        l.simulationOrderId, l.orderType, l.fromStatus, l.toStatus, l.minute, l.createdAtMinute,
                        l.courierId, l.deliveryCostMdl, l.customerPriceMdl, l.maxDeliveryMinutes, l.late))
                .toList();
    }

    @Override
    public long eventCountForRun(String runId) {
        return events.countByRunId(runId);
    }

    @Override
    public List<RunProgress> progressForComparison(String comparisonId) {
        return events.countByRunForComparison(comparisonId).stream()
                .map(row -> new RunProgress((String) row[0], (String) row[1], ((Number) row[2]).longValue()))
                .toList();
    }

    private static OrderFact toFact(OrderFactEntity f) {
        return new OrderFact(f.orderId, f.runId, f.comparisonId, f.strategy, f.simulationOrderId, f.orderType,
                f.status, f.createdAtMinute, f.deliveredAtMinute, f.courierId, f.deliveryCostMdl,
                f.customerPriceMdl, f.late);
    }
}
