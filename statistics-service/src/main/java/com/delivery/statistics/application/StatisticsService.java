package com.delivery.statistics.application;

import com.delivery.statistics.domain.event.OrderStatusChangedEvent;
import com.delivery.statistics.domain.model.OrderFact;
import com.delivery.statistics.domain.report.MetricGroup;
import com.delivery.statistics.domain.report.ReportFactory;

import java.util.List;

/** Application layer: records incoming events and builds reports on request. */
public class StatisticsService {

    private final StatisticsStore store;
    private final ReportFactory reports;

    public StatisticsService(StatisticsStore store, ReportFactory reports) {
        this.store = store;
        this.reports = reports;
    }

    /** @return false if the event was a duplicate and was ignored */
    public boolean handle(OrderStatusChangedEvent event) {
        return store.record(event);
    }

    public MetricGroup runReport(String runId) {
        List<OrderFact> facts = store.factsForRun(runId);
        String strategy = facts.isEmpty() ? "unknown" : facts.get(0).strategy();
        return reports.runReport("Run " + runId + " (" + strategy + ")", facts);
    }

    public MetricGroup comparisonReport(String comparisonId) {
        return reports.comparisonReport(comparisonId, store.factsForComparison(comparisonId));
    }

    public long eventsReceived(String runId) {
        return store.eventCountForRun(runId);
    }

    public List<StatisticsStore.RunProgress> comparisonProgress(String comparisonId) {
        return store.progressForComparison(comparisonId);
    }

    public List<OrderStatusChangedEvent> eventLog(String runId) {
        return store.eventsForRun(runId);
    }
}
