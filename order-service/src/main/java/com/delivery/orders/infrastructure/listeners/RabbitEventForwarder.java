package com.delivery.orders.infrastructure.listeners;

import com.delivery.orders.domain.event.OrderEventListener;
import com.delivery.orders.domain.event.OrderStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

/**
 * Observer #2: forwards events to RabbitMQ, where statistics-service consumes them.
 * This is where the in-process Observer meets the asynchronous publish/subscribe between services.
 */
public class RabbitEventForwarder implements OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(RabbitEventForwarder.class);

    private final RabbitTemplate rabbit;
    private final String exchange;
    private final String routingKey;

    public RabbitEventForwarder(RabbitTemplate rabbit, String exchange, String routingKey) {
        this.rabbit = rabbit;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    @Override
    public void onStatusChanged(OrderStatusChangedEvent event) {
        try {
            rabbit.convertAndSend(exchange, routingKey, event);
        } catch (AmqpException e) {
            // Statistics are not critical for the order flow; the simulation keeps going.
            log.warn("Could not publish event for order {}: {}", event.orderId(), e.getMessage());
        }
    }
}
