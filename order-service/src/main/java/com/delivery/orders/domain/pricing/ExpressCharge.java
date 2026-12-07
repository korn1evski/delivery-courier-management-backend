package com.delivery.orders.domain.pricing;

/** Express delivery: +40% of the price so far. */
public class ExpressCharge extends PriceDecorator {

    public ExpressCharge(DeliveryPrice inner) {
        super(inner);
    }

    @Override protected double extraMdl() { return inner.totalMdl() * 0.40; }
    @Override protected String label() { return "Express +40%"; }
}
