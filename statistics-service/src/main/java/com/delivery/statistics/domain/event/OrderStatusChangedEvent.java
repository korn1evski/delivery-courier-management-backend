package com.delivery.statistics.domain.event;

/**
 * Message contract received from order-service over RabbitMQ.
 * Each service keeps its own copy of the contract (no shared library), as usual in microservices.
 */
public record OrderStatusChangedEvent(
        String orderId,
        String runId,
        String comparisonId,
        String strategy,
        String simulationOrderId,
        String orderType,
        String fromStatus,
        String toStatus,
        int minute,
        int createdAtMinute,
        String courierId,
        Double deliveryCostMdl,
        double customerPriceMdl,
        int maxDeliveryMinutes,
        boolean late) {
}
