package com.delivery.simulation.domain.model;

import com.delivery.simulation.domain.dispatch.DispatchDecision;

/** Runtime state of one order inside one simulation run. */
public class SimOrder {

    private final OrderSpec spec;
    private final String externalId;
    private SimOrderStatus status = SimOrderStatus.CREATED;
    private String courierId;
    private Integer assignedAt;
    private Integer pickedUpAt;
    private Integer deliveredAt;
    private double km;
    private double costMdl;
    private DispatchDecision dispatchDecision;

    public SimOrder(OrderSpec spec, String externalId) {
        this.spec = spec;
        this.externalId = externalId;
    }

    public void markAssigned(String courierId, int minute) {
        this.courierId = courierId;
        this.assignedAt = minute;
        this.status = SimOrderStatus.ASSIGNED;
    }

    public void markPickedUp(int minute) {
        this.pickedUpAt = minute;
        this.status = SimOrderStatus.PICKED_UP;
    }

    public void markInTransit() {
        this.status = SimOrderStatus.IN_TRANSIT;
    }

    public void markDelivered(int minute, double costMdl) {
        this.deliveredAt = minute;
        this.costMdl = costMdl;
        this.status = SimOrderStatus.DELIVERED;
    }

    public void markCancelled() {
        this.status = SimOrderStatus.CANCELLED;
    }

    public void addKm(double km) { this.km += km; }

    public void recordDispatch(DispatchDecision decision) { this.dispatchDecision = decision; }

    /** Minutes from order creation to delivery, or null if not delivered. */
    public Integer deliveryMinutes() {
        return deliveredAt == null ? null : deliveredAt - spec.createdAtMinute();
    }

    public String getId() { return spec.id(); }
    public OrderSpec getSpec() { return spec; }
    public String getExternalId() { return externalId; }
    public SimOrderStatus getStatus() { return status; }
    public String getCourierId() { return courierId; }
    public Integer getAssignedAt() { return assignedAt; }
    public Integer getPickedUpAt() { return pickedUpAt; }
    public Integer getDeliveredAt() { return deliveredAt; }
    public double getKm() { return km; }
    public double getCostMdl() { return costMdl; }
    public DispatchDecision getDispatchDecision() { return dispatchDecision; }
}
