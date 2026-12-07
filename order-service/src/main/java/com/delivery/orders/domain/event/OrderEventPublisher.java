package com.delivery.orders.domain.event;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * OBSERVER pattern (subject).
 *
 * <p>Problem: when an order changes status, several unrelated things must happen: write an audit
 * trail, send the event to statistics-service, warn about late deliveries. If the order service
 * called each of them directly, it would depend on all of them and change whenever one is added.
 *
 * <p>Solution: the service only notifies this publisher. Listeners subscribe independently; adding
 * a new reaction (e.g. an SMS notification) is a new listener class and no change here.
 */
public class OrderEventPublisher {

    private final List<OrderEventListener> listeners = new CopyOnWriteArrayList<>();

    public OrderEventPublisher(List<OrderEventListener> initialListeners) {
        listeners.addAll(initialListeners);
    }

    public void subscribe(OrderEventListener listener) {
        listeners.add(listener);
    }

    public void unsubscribe(OrderEventListener listener) {
        listeners.remove(listener);
    }

    public void publish(OrderStatusChangedEvent event) {
        for (OrderEventListener listener : listeners) {
            listener.onStatusChanged(event);
        }
    }
}
