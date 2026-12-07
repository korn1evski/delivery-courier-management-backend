package com.delivery.orders.domain.model;

/** Parcels: may be heavy and insured, longest time limit. */
public class ParcelOrder extends Order {

    public ParcelOrder(String id, OrderDraft draft) {
        super(id, draft);
    }

    @Override public OrderType type() { return OrderType.PARCEL; }
    @Override public double basePriceMdl() { return 40.0; }
    @Override public int maxDeliveryMinutes() { return 240; }

    @Override
    public void validate() {
        super.validate();
        if (getDraft().weightKg() > 30.0) throw new IllegalArgumentException("Parcels cannot exceed 30 kg");
    }
}
