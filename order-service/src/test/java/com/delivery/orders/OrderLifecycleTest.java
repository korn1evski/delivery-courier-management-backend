package com.delivery.orders;

import com.delivery.orders.domain.factory.OrderCreators;
import com.delivery.orders.domain.model.Order;
import com.delivery.orders.domain.model.OrderDraft;
import com.delivery.orders.domain.model.OrderStatus;
import com.delivery.orders.domain.model.OrderType;
import com.delivery.orders.domain.model.ParcelOrder;
import com.delivery.orders.domain.pricing.PricingService;
import com.delivery.orders.domain.state.InvalidTransitionException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderLifecycleTest {

    private final OrderCreators creators = new OrderCreators();

    private OrderDraft draft(double weight, boolean express, boolean insured) {
        return new OrderDraft("run", null, "NEAREST", "O1", weight, 0, 0, 4, 4, 2.0, express, insured, 5);
    }

    @Test
    void factoryMethodBuildsTheRightSubclass() {
        Order order = creators.forType(OrderType.PARCEL).create("id", draft(12, false, true));
        assertInstanceOf(ParcelOrder.class, order);
        assertEquals(240, order.maxDeliveryMinutes());
    }

    @Test
    void factoryMethodAppliesTypeRules() {
        assertThrows(IllegalArgumentException.class,
                () -> creators.forType(OrderType.FOOD).create("id", draft(6, false, false)));
        assertThrows(IllegalArgumentException.class,
                () -> creators.forType(OrderType.FOOD).create("id", draft(1, false, true)));
    }

    @Test
    void stateAllowsTheHappyPath() {
        Order order = creators.forType(OrderType.FOOD).create("id", draft(1, false, false));
        order.assign("C1", 6);
        order.pickUp(10);
        order.startTransit(11);
        order.deliver(20, 40.0);
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        assertEquals(Integer.valueOf(15), order.deliveryMinutes());
        assertEquals(4, order.drainChanges().size());
    }

    @Test
    void stateRejectsCancellationAfterPickup() {
        Order order = creators.forType(OrderType.FOOD).create("id", draft(1, false, false));
        assertTrue(order.canCancel());
        order.assign("C1", 1);
        order.pickUp(2);
        assertFalse(order.canCancel());
        assertThrows(InvalidTransitionException.class, () -> order.cancel(3));
    }

    @Test
    void stateRejectsSkippingSteps() {
        Order order = creators.forType(OrderType.GROCERY).create("id", draft(3, false, false));
        assertThrows(InvalidTransitionException.class, () -> order.deliver(5, 10.0));
    }

    @Test
    void decoratorsStackCharges() {
        Order order = creators.forType(OrderType.PARCEL).create("id", draft(12, true, true));
        new PricingService().applyTo(order);
        // base 40 + 2 km x 5 = 50; heavy +25 = 75; insurance 20 + 2x12 = +44 → 119; express +40% → 166.6
        assertEquals(166.6, order.getCustomerPriceMdl(), 0.001);
    }
}
