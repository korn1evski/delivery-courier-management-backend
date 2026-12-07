package com.delivery.orders.domain.pricing;

import com.delivery.orders.domain.model.Order;

/** Assembles the decorator chain that matches an order's options. */
public class PricingService {

    public DeliveryPrice priceFor(Order order) {
        DeliveryPrice price = new BaseDeliveryPrice(order);
        if (order.getDraft().weightKg() > HeavyItemSurcharge.THRESHOLD_KG) {
            price = new HeavyItemSurcharge(price);
        }
        if (order.getDraft().insured()) {
            price = new InsuranceCharge(price, order.getDraft().weightKg());
        }
        if (order.getDraft().express()) {
            price = new ExpressCharge(price);
        }
        return price;
    }

    public void applyTo(Order order) {
        DeliveryPrice price = priceFor(order);
        double rounded = Math.round(price.totalMdl() * 100.0) / 100.0;
        order.applyPrice(rounded, String.join("; ", price.breakdown()));
    }
}
