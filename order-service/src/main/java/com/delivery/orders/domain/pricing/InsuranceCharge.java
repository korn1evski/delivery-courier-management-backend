package com.delivery.orders.domain.pricing;

/** Insurance: 20 MDL plus 2 MDL per kg. */
public class InsuranceCharge extends PriceDecorator {

    private final double weightKg;

    public InsuranceCharge(DeliveryPrice inner, double weightKg) {
        super(inner);
        this.weightKg = weightKg;
    }

    @Override protected double extraMdl() { return 20.0 + 2.0 * weightKg; }
    @Override protected String label() { return "Insurance"; }
}
