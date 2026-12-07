package com.delivery.orders.domain.pricing;

import com.delivery.orders.domain.model.Order;

import java.util.List;

/** Concrete component: type base price plus a per-kilometre rate. */
public class BaseDeliveryPrice implements DeliveryPrice {

    static final double MDL_PER_KM = 5.0;

    private final Order order;

    public BaseDeliveryPrice(Order order) {
        this.order = order;
    }

    @Override
    public double totalMdl() {
        return order.basePriceMdl() + MDL_PER_KM * order.getDraft().routeKm();
    }

    @Override
    public List<String> breakdown() {
        return List.of(String.format("Base %s: %.2f MDL + %.2f km x %.2f MDL",
                order.type(), order.basePriceMdl(), order.getDraft().routeKm(), MDL_PER_KM));
    }
}
