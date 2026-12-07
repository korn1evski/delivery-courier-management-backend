package com.delivery.orders.domain.factory;

import com.delivery.orders.domain.model.Order;
import com.delivery.orders.domain.model.OrderDraft;
import com.delivery.orders.domain.model.OrderType;

/**
 * FACTORY METHOD pattern.
 *
 * <p>Problem: food, grocery and parcel orders follow different rules (weight limits, insurance,
 * time limits, base price). Code that creates orders should not need a switch over types, and
 * adding a new type (e.g. pharmacy) should not change existing creation code.
 *
 * <p>Solution: {@link #create} is the common creation algorithm (build, then validate). Each
 * subclass overrides the factory method {@link #newOrder} to decide which concrete Order is built.
 */
public abstract class OrderCreator {

    public final Order create(String id, OrderDraft draft) {
        Order order = newOrder(id, draft);
        order.validate();
        return order;
    }

    /** Factory method. */
    protected abstract Order newOrder(String id, OrderDraft draft);

    public abstract OrderType supports();

    /** Rebuilds an order from storage with the same creator (no validation: data was valid when saved). */
    public final Order rebuild(String id, OrderDraft draft) {
        return newOrder(id, draft);
    }
}
