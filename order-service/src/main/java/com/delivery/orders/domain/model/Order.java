package com.delivery.orders.domain.model;

import com.delivery.orders.domain.state.OrderState;

import java.util.ArrayList;
import java.util.List;

/**
 * Order aggregate (the "product" of the Factory Method and the "context" of the State pattern).
 *
 * <p>Type-specific rules (base price, delivery time limit, validation) are defined by subclasses
 * {@link FoodOrder}, {@link GroceryOrder} and {@link ParcelOrder}. Lifecycle actions are delegated
 * to the current {@link OrderState}.
 */
public abstract class Order {

    private final String id;
    private final OrderDraft draft;

    private OrderStatus status = OrderStatus.CREATED;
    private String courierId;
    private Integer assignedAt;
    private Integer pickedUpAt;
    private Integer deliveredAt;
    private Integer cancelledAt;
    private Double deliveryCostMdl;
    private double customerPriceMdl;
    private String priceBreakdown = "";

    private final List<StatusChange> pendingChanges = new ArrayList<>();

    protected Order(String id, OrderDraft draft) {
        this.id = id;
        this.draft = draft;
    }

    // ---- Type-specific rules (overridden by subclasses) ----

    public abstract OrderType type();

    /** Base customer price for this order type, before distance and extras, in MDL. */
    public abstract double basePriceMdl();

    /** Delivery-time target for this type, in minutes from creation. */
    public abstract int maxDeliveryMinutes();

    /** Validates type-specific constraints. Throws IllegalArgumentException if invalid. */
    public void validate() {
        if (draft.weightKg() <= 0) throw new IllegalArgumentException("weightKg must be positive");
        if (draft.routeKm() < 0) throw new IllegalArgumentException("routeKm cannot be negative");
    }

    // ---- Lifecycle: delegated to the State pattern ----

    public void assign(String courierId, int minute) { status.state().assign(this, courierId, minute); }
    public void pickUp(int minute) { status.state().pickUp(this, minute); }
    public void startTransit(int minute) { status.state().startTransit(this, minute); }
    public void deliver(int minute, double costMdl) { status.state().deliver(this, minute, costMdl); }
    public void cancel(int minute) { status.state().cancel(this, minute); }
    public boolean canCancel() { return status.state().canCancel(); }

    // ---- Called only by state objects ----

    public void changeStatus(OrderStatus newStatus, int minute) {
        pendingChanges.add(new StatusChange(status, newStatus, minute));
        if (newStatus == OrderStatus.CANCELLED) {
            cancelledAt = minute;
        }
        status = newStatus;
    }

    public void recordAssignment(String courierId, int minute) {
        this.courierId = courierId;
        this.assignedAt = minute;
    }

    public void recordPickup(int minute) { this.pickedUpAt = minute; }

    public void recordDelivery(int minute, double costMdl) {
        this.deliveredAt = minute;
        this.deliveryCostMdl = costMdl;
    }

    // ---- Pricing and persistence support ----

    public void applyPrice(double priceMdl, String breakdown) {
        this.customerPriceMdl = priceMdl;
        this.priceBreakdown = breakdown;
    }

    /** Restores persisted state without generating events (used by the repository adapter). */
    public void restore(OrderStatus status, String courierId, Integer assignedAt, Integer pickedUpAt,
                        Integer deliveredAt, Integer cancelledAt, Double deliveryCostMdl,
                        double customerPriceMdl, String priceBreakdown) {
        this.status = status;
        this.courierId = courierId;
        this.assignedAt = assignedAt;
        this.pickedUpAt = pickedUpAt;
        this.deliveredAt = deliveredAt;
        this.cancelledAt = cancelledAt;
        this.deliveryCostMdl = deliveryCostMdl;
        this.customerPriceMdl = customerPriceMdl;
        this.priceBreakdown = priceBreakdown;
    }

    /** Returns and clears transitions not yet published (consumed by the application service). */
    public List<StatusChange> drainChanges() {
        List<StatusChange> copy = List.copyOf(pendingChanges);
        pendingChanges.clear();
        return copy;
    }

    public Integer deliveryMinutes() {
        return deliveredAt == null ? null : deliveredAt - draft.createdAtMinute();
    }

    public boolean isLate() {
        Integer minutes = deliveryMinutes();
        return minutes != null && minutes > maxDeliveryMinutes();
    }

    public String getId() { return id; }
    public OrderDraft getDraft() { return draft; }
    public OrderStatus getStatus() { return status; }
    public String getCourierId() { return courierId; }
    public Integer getAssignedAt() { return assignedAt; }
    public Integer getPickedUpAt() { return pickedUpAt; }
    public Integer getDeliveredAt() { return deliveredAt; }
    public Integer getCancelledAt() { return cancelledAt; }
    public Double getDeliveryCostMdl() { return deliveryCostMdl; }
    public double getCustomerPriceMdl() { return customerPriceMdl; }
    public String getPriceBreakdown() { return priceBreakdown; }
}
