package com.delivery.orders.domain.pricing;

import java.util.List;

/**
 * Component interface of the DECORATOR pattern.
 *
 * <p>Problem: a customer price can include any combination of extras (express, insurance, heavy
 * item). One subclass per combination would explode (2³ classes for three extras), and a long
 * if/else in one method would be hard to extend.
 *
 * <p>Solution: start from {@link BaseDeliveryPrice} and wrap it in one decorator per extra. Each
 * decorator adds its own charge and a line to the breakdown, and they can be combined freely.
 */
public interface DeliveryPrice {

    double totalMdl();

    /** Human-readable lines, e.g. "Express +40%: 22.40 MDL". */
    List<String> breakdown();
}
