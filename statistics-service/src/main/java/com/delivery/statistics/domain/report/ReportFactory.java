package com.delivery.statistics.domain.report;

import com.delivery.statistics.domain.model.OrderFact;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Builds Composite report trees from order facts. */
public class ReportFactory {

    /** Report for one run: Deliveries / Time / Cost / Workload groups. */
    public MetricGroup runReport(String title, List<OrderFact> facts) {
        RunMetrics m = RunMetrics.of(facts);

        MetricGroup deliveries = new MetricGroup("Deliveries")
                .metric("Total orders", m.total, "")
                .metric("Completed", m.delivered, "")
                .metric("Cancelled", m.cancelled, "")
                .metric("Not finished", m.total - m.delivered - m.cancelled, "")
                .metric("Late", m.late, "");

        MetricGroup time = new MetricGroup("Time")
                .metric("Average delivery time", m.avgMinutes, "min")
                .metric("Longest delivery time", m.maxMinutes, "min");

        MetricGroup cost = new MetricGroup("Cost")
                .metric("Total courier cost", m.totalCost, "MDL")
                .metric("Average cost per delivery", m.delivered == 0 ? 0 : m.totalCost / m.delivered, "MDL")
                .metric("Customer revenue", m.revenue, "MDL")
                .metric("Margin", m.revenue - m.totalCost, "MDL");

        MetricGroup perCourier = new MetricGroup("Deliveries per courier");
        m.workload.forEach((courier, count) -> perCourier.metric(courier, count, "orders"));
        MetricGroup workload = new MetricGroup("Workload")
                .add(perCourier)
                .metric("Spread (max - min)", m.workloadSpread(), "orders");

        return new MetricGroup(title).add(deliveries).add(time).add(cost).add(workload);
    }

    /** Comparison report: one group per strategy plus a summary of who did best. */
    public MetricGroup comparisonReport(String comparisonId, List<OrderFact> facts) {
        Map<String, List<OrderFact>> byStrategy = facts.stream()
                .collect(Collectors.groupingBy(OrderFact::strategy, TreeMap::new, Collectors.toList()));

        MetricGroup root = new MetricGroup("Strategy comparison " + comparisonId);
        List<Map.Entry<String, RunMetrics>> metrics = new ArrayList<>();
        byStrategy.forEach((strategy, list) -> {
            root.add(runReport(strategy, list));
            metrics.add(Map.entry(strategy, RunMetrics.of(list)));
        });

        if (!metrics.isEmpty()) {
            MetricGroup best = new MetricGroup("Best result per metric");
            addBest(best, metrics, "Most deliveries", Comparator.comparingDouble(e -> -e.getValue().delivered), e -> e.delivered, "");
            addBest(best, metrics, "Fastest average delivery",
                    Comparator.comparingDouble(e -> e.getValue().avgMinutes), e -> e.avgMinutes, "min");
            addBest(best, metrics, "Lowest total cost",
                    Comparator.comparingDouble(e -> e.getValue().totalCost), e -> e.totalCost, "MDL");
            addBest(best, metrics, "Most even workload",
                    Comparator.comparingDouble(e -> e.getValue().workloadSpread()), RunMetrics::workloadSpread, "orders spread");
            root.add(best);
        }
        return root;
    }

    private void addBest(MetricGroup group, List<Map.Entry<String, RunMetrics>> metrics, String label,
                         Comparator<Map.Entry<String, RunMetrics>> order,
                         java.util.function.ToDoubleFunction<RunMetrics> value, String unit) {
        Map.Entry<String, RunMetrics> winner = metrics.stream().min(order).orElseThrow();
        double best = value.applyAsDouble(winner.getValue());
        List<String> tied = metrics.stream()
                .filter(e -> Math.abs(value.applyAsDouble(e.getValue()) - best) < 1e-9)
                .map(Map.Entry::getKey)
                .toList();
        String who = tied.size() == 1 ? tied.get(0) : "tie between " + String.join(", ", tied);
        group.add(new MetricGroup(label + ": " + who).metric("Value", best, unit));
    }

    /** Raw numbers for one run. */
    static final class RunMetrics {
        int total;
        int delivered;
        int cancelled;
        int late;
        double avgMinutes;
        double maxMinutes;
        double totalCost;
        double revenue;
        Map<String, Integer> workload = new TreeMap<>();

        static RunMetrics of(List<OrderFact> facts) {
            RunMetrics m = new RunMetrics();
            m.total = facts.size();
            for (OrderFact f : facts) {
                // Couriers that were assigned work but finished nothing still count, with 0.
                if (f.courierId() != null) m.workload.putIfAbsent(f.courierId(), 0);
                if (f.delivered()) {
                    m.delivered++;
                    m.totalCost += f.deliveryCostMdl() == null ? 0 : f.deliveryCostMdl();
                    m.revenue += f.customerPriceMdl();
                    if (f.late()) m.late++;
                    if (f.courierId() != null) m.workload.merge(f.courierId(), 1, Integer::sum);
                } else if (f.cancelled()) {
                    m.cancelled++;
                }
            }
            List<Integer> minutes = facts.stream().map(OrderFact::deliveryMinutes).filter(Objects::nonNull).toList();
            m.avgMinutes = minutes.stream().mapToInt(Integer::intValue).average().orElse(0);
            m.maxMinutes = minutes.stream().mapToInt(Integer::intValue).max().orElse(0);
            return m;
        }

        double workloadSpread() {
            if (workload.isEmpty()) return 0;
            int max = workload.values().stream().mapToInt(Integer::intValue).max().orElse(0);
            int min = workload.values().stream().mapToInt(Integer::intValue).min().orElse(0);
            return max - min;
        }
    }
}
