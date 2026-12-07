package com.delivery.statistics;

import com.delivery.statistics.domain.model.OrderFact;
import com.delivery.statistics.domain.report.MetricGroup;
import com.delivery.statistics.domain.report.ReportFactory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportFactoryTest {

    private OrderFact delivered(String id, String strategy, String courier, int minutes, double cost) {
        return new OrderFact(id, "run-" + strategy, "cmp", strategy, id, "FOOD", "DELIVERED",
                0, minutes, courier, cost, 80, false);
    }

    @Test
    void compositeTreatsGroupsAndLeavesAlike() {
        MetricGroup report = new ReportFactory().runReport("Run", List.of(
                delivered("a", "NEAREST", "C1", 10, 50),
                delivered("b", "NEAREST", "C2", 20, 70)));
        // Deliveries 5 + Time 2 + Cost 4 + Workload (2 couriers + spread) 3
        assertEquals(14, report.metricCount());
        assertTrue(String.join("\n", report.render(0)).contains("Average delivery time: 15 min"));
    }

    @Test
    void comparisonNamesTheWinnerPerMetric() {
        MetricGroup report = new ReportFactory().comparisonReport("cmp", List.of(
                delivered("a", "NEAREST", "C1", 10, 90),
                delivered("b", "LOWEST_COST", "C1", 25, 40)));
        String text = String.join("\n", report.render(0));
        assertTrue(text.contains("Fastest average delivery: NEAREST"));
        assertTrue(text.contains("Lowest total cost: LOWEST_COST"));
        assertTrue(text.contains("Most deliveries: tie between"));
    }
}
