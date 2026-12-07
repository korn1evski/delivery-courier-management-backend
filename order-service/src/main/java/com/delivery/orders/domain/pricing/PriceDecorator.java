package com.delivery.orders.domain.pricing;

import java.util.ArrayList;
import java.util.List;

/** Base decorator: wraps another price and adds one charge to it. */
public abstract class PriceDecorator implements DeliveryPrice {

    protected final DeliveryPrice inner;

    protected PriceDecorator(DeliveryPrice inner) {
        this.inner = inner;
    }

    protected abstract double extraMdl();

    protected abstract String label();

    @Override
    public double totalMdl() {
        return inner.totalMdl() + extraMdl();
    }

    @Override
    public List<String> breakdown() {
        List<String> lines = new ArrayList<>(inner.breakdown());
        lines.add(String.format("%s: +%.2f MDL", label(), extraMdl()));
        return lines;
    }
}
