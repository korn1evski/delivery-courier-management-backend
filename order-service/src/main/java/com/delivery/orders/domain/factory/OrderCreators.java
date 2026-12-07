package com.delivery.orders.domain.factory;

import com.delivery.orders.domain.model.FoodOrder;
import com.delivery.orders.domain.model.GroceryOrder;
import com.delivery.orders.domain.model.Order;
import com.delivery.orders.domain.model.OrderDraft;
import com.delivery.orders.domain.model.OrderType;
import com.delivery.orders.domain.model.ParcelOrder;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Concrete creators and a lookup by order type. */
public final class OrderCreators {

    public static class FoodOrderCreator extends OrderCreator {
        @Override protected Order newOrder(String id, OrderDraft draft) { return new FoodOrder(id, draft); }
        @Override public OrderType supports() { return OrderType.FOOD; }
    }

    public static class GroceryOrderCreator extends OrderCreator {
        @Override protected Order newOrder(String id, OrderDraft draft) { return new GroceryOrder(id, draft); }
        @Override public OrderType supports() { return OrderType.GROCERY; }
    }

    public static class ParcelOrderCreator extends OrderCreator {
        @Override protected Order newOrder(String id, OrderDraft draft) { return new ParcelOrder(id, draft); }
        @Override public OrderType supports() { return OrderType.PARCEL; }
    }

    private final Map<OrderType, OrderCreator> creators = new EnumMap<>(OrderType.class);

    public OrderCreators() {
        this(List.of(new FoodOrderCreator(), new GroceryOrderCreator(), new ParcelOrderCreator()));
    }

    public OrderCreators(List<OrderCreator> all) {
        all.forEach(c -> creators.put(c.supports(), c));
    }

    public OrderCreator forType(OrderType type) {
        OrderCreator creator = creators.get(type);
        if (creator == null) {
            throw new IllegalArgumentException("No creator registered for order type " + type);
        }
        return creator;
    }
}
