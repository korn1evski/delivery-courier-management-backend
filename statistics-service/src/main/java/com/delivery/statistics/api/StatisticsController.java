package com.delivery.statistics.api;

import com.delivery.statistics.application.StatisticsService;
import com.delivery.statistics.application.StatisticsStore.RunProgress;
import com.delivery.statistics.domain.event.OrderStatusChangedEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

    private final StatisticsService statistics;

    public StatisticsController(StatisticsService statistics) {
        this.statistics = statistics;
    }

    /** Composite report tree for one run. */
    @GetMapping("/runs/{runId}")
    public Map<String, Object> runReport(@PathVariable String runId) {
        return statistics.runReport(runId).toNode();
    }

    /** The same report as indented text (handy for the written report and debugging). */
    @GetMapping(value = "/runs/{runId}/text", produces = "text/plain")
    public String runReportText(@PathVariable String runId) {
        return String.join("\n", statistics.runReport(runId).render(0));
    }

    /**
     * How many events have arrived for a run. Events travel asynchronously through RabbitMQ, so
     * the frontend compares this with the number simulation-service sent before trusting a report.
     */
    @GetMapping("/runs/{runId}/progress")
    public Map<String, Object> runProgress(@PathVariable String runId) {
        return Map.of("runId", runId, "eventsReceived", statistics.eventsReceived(runId));
    }

    @GetMapping("/comparisons/{comparisonId}/progress")
    public List<RunProgress> comparisonProgress(@PathVariable String comparisonId) {
        return statistics.comparisonProgress(comparisonId);
    }

    @GetMapping("/runs/{runId}/events")
    public List<OrderStatusChangedEvent> events(@PathVariable String runId) {
        return statistics.eventLog(runId);
    }

    /** Composite comparison tree: one subtree per strategy plus "Best result per metric". */
    @GetMapping("/comparisons/{comparisonId}")
    public Map<String, Object> comparison(@PathVariable String comparisonId) {
        return statistics.comparisonReport(comparisonId).toNode();
    }

    @GetMapping(value = "/comparisons/{comparisonId}/text", produces = "text/plain")
    public String comparisonText(@PathVariable String comparisonId) {
        return String.join("\n", statistics.comparisonReport(comparisonId).render(0));
    }
}
