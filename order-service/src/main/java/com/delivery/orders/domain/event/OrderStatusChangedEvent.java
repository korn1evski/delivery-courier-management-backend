package com.delivery.orders.domain.event;

import com.delivery.orders.domain.model.Order;
import com.delivery.orders.domain.model.StatusChange;

/**
 * Event published on every order status change. It is also the message contract consumed by
 * statistics-service, so it carries everything needed for metrics.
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

    public static OrderStatusChangedEvent of(Order order, StatusChange change) {
        var d = order.getDraft();
        return new OrderStatusChangedEvent(order.getId(), d.runId(), d.comparisonId(), d.strategy(),
                d.simulationOrderId(), order.type().name(),
                change.from() == null ? null : change.from().name(), change.to().name(),
                change.minute(), d.createdAtMinute(), order.getCourierId(), order.getDeliveryCostMdl(),
                order.getCustomerPriceMdl(), order.maxDeliveryMinutes(), order.isLate());
    }
}
