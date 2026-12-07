package com.delivery.orders.domain.model;

/** Hot food: light, must arrive fast, cannot be insured. */
public class FoodOrder extends Order {

    public FoodOrder(String id, OrderDraft draft) {
        super(id, draft);
    }

    @Override public OrderType type() { return OrderType.FOOD; }
    @Override public double basePriceMdl() { return 45.0; }
    @Override public int maxDeliveryMinutes() { return 45; }

    @Override
    public void validate() {
        super.validate();
        if (getDraft().weightKg() > 5.0) throw new IllegalArgumentException("Food orders cannot exceed 5 kg");
        if (getDraft().insured()) throw new IllegalArgumentException("Food orders cannot be insured");
    }
}
