package com.delivery.statistics.domain.model;

/** The latest known state of one order, as seen by statistics-service. */
public record OrderFact(
        String orderId,
        String runId,
        String comparisonId,
        String strategy,
        String simulationOrderId,
        String orderType,
        String status,
        int createdAtMinute,
        Integer deliveredAtMinute,
        String courierId,
        Double deliveryCostMdl,
        double customerPriceMdl,
        boolean late) {

    public boolean delivered() {
        return "DELIVERED".equals(status);
    }

    public boolean cancelled() {
        return "CANCELLED".equals(status);
    }

    public Integer deliveryMinutes() {
        return deliveredAtMinute == null ? null : deliveredAtMinute - createdAtMinute;
    }
}
