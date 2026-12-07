package com.delivery.simulation.domain.engine;

import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.SimOrder;
import com.delivery.simulation.domain.model.SimOrderStatus;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Live metrics for the dashboard while a run is in progress.
 * Persistent reports and comparisons are produced by statistics-service.
 */
public record RunSummary(
        String runId,
        String strategy,
        String state,
        int minute,
        int totalOrders,
        int delivered,
        int cancelled,
        int inProgress,
        double averageDeliveryMinutes,
        double totalCostMdl,
        Map<String, Integer> workloadByCourier,
        int orderEventsSent,
        int speed) {

    public static RunSummary of(SimulationRun run) {
        int delivered = 0;
        int cancelled = 0;
        int inProgress = 0;
        double cost = 0;
        for (SimOrder o : run.getOrders()) {
            if (o.getStatus() == SimOrderStatus.DELIVERED) {
                delivered++;
                cost += o.getCostMdl();
            } else if (o.getStatus() == SimOrderStatus.CANCELLED) {
                cancelled++;
            } else {
                inProgress++;
            }
        }
        double avg = run.getOrders().stream()
                .map(SimOrder::deliveryMinutes)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0);
        Map<String, Integer> workload = new LinkedHashMap<>();
        for (Courier c : run.getCouriers()) {
            workload.put(c.getId(), c.getCompletedDeliveries());
        }
        return new RunSummary(run.getId(), run.getStrategyType().name(), run.getState().name(), run.getClock(),
                run.getTotalOrders(), delivered, cancelled, inProgress,
                Math.round(avg * 10.0) / 10.0, Math.round(cost * 100.0) / 100.0, workload,
                run.getOrderEventsSent(), run.getSpeed());
    }
}
