package com.delivery.orders.api;

import com.delivery.orders.application.OrderAction;
import com.delivery.orders.domain.model.Order;
import com.delivery.orders.domain.model.OrderDraft;
import com.delivery.orders.domain.model.OrderType;
import com.delivery.orders.infrastructure.persistence.OrderHistoryEntity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public final class OrderDtos {

    private OrderDtos() {}

    public record CreateOrderRequest(
            @NotBlank String runId,
            String comparisonId,
            String strategy,
            @NotBlank String simulationOrderId,
            @NotNull OrderType type,
            @Positive double weightKg,
            double pickupX, double pickupY,
            double dropoffX, double dropoffY,
            @PositiveOrZero double routeKm,
            boolean express,
            boolean insured,
            @PositiveOrZero int minute) {

        public OrderDraft toDraft() {
            return new OrderDraft(runId, comparisonId, strategy, simulationOrderId, weightKg,
                    pickupX, pickupY, dropoffX, dropoffY, routeKm, express, insured, minute);
        }
    }

    public record ActionRequest(@NotNull OrderAction action, @PositiveOrZero int minute, String courierId, Double costMdl) {}

    public record OrderResponse(String id, String runId, String simulationOrderId, String type, String status,
                                boolean canCancel, String courierId, double weightKg, boolean express, boolean insured,
                                int createdAtMinute, Integer assignedAt, Integer pickedUpAt, Integer deliveredAt,
                                Integer cancelledAt, int maxDeliveryMinutes, boolean late, Double deliveryCostMdl,
                                double customerPriceMdl, String priceBreakdown) {

        public static OrderResponse of(Order o) {
            var d = o.getDraft();
            return new OrderResponse(o.getId(), d.runId(), d.simulationOrderId(), o.type().name(), o.getStatus().name(),
                    o.canCancel(), o.getCourierId(), d.weightKg(), d.express(), d.insured(), d.createdAtMinute(),
                    o.getAssignedAt(), o.getPickedUpAt(), o.getDeliveredAt(), o.getCancelledAt(),
                    o.maxDeliveryMinutes(), o.isLate(), o.getDeliveryCostMdl(), o.getCustomerPriceMdl(),
                    o.getPriceBreakdown());
        }
    }

    public record HistoryResponse(String fromStatus, String toStatus, int minute, String courierId) {
        public static HistoryResponse of(OrderHistoryEntity e) {
            return new HistoryResponse(e.fromStatus, e.toStatus, e.minute, e.courierId);
        }
    }
}
