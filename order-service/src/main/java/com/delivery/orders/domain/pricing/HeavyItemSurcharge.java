package com.delivery.orders.domain.pricing;

/** Heavy item: flat 25 MDL for orders over 10 kg. */
public class HeavyItemSurcharge extends PriceDecorator {

    public static final double THRESHOLD_KG = 10.0;

    public HeavyItemSurcharge(DeliveryPrice inner) {
        super(inner);
    }

    @Override protected double extraMdl() { return 25.0; }
    @Override protected String label() { return "Heavy item (over 10 kg)"; }
}
