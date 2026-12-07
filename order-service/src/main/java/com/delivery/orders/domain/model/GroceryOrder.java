package com.delivery.orders.domain.model;

/** Groceries: heavier bags, moderate time limit, cannot be insured. */
public class GroceryOrder extends Order {

    public GroceryOrder(String id, OrderDraft draft) {
        super(id, draft);
    }

    @Override public OrderType type() { return OrderType.GROCERY; }
    @Override public double basePriceMdl() { return 55.0; }
    @Override public int maxDeliveryMinutes() { return 90; }

    @Override
    public void validate() {
        super.validate();
        if (getDraft().weightKg() > 15.0) throw new IllegalArgumentException("Grocery orders cannot exceed 15 kg");
        if (getDraft().insured()) throw new IllegalArgumentException("Grocery orders cannot be insured");
    }
}
