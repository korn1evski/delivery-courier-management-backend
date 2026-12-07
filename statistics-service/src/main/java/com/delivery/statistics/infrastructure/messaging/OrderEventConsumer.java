package com.delivery.statistics.infrastructure.messaging;

import com.delivery.statistics.application.StatisticsService;
import com.delivery.statistics.domain.event.OrderStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Subscriber side of the publish/subscribe link between order-service and statistics-service. */
@Component
public class OrderEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    private final StatisticsService statistics;

    public OrderEventConsumer(StatisticsService statistics) {
        this.statistics = statistics;
    }

    @RabbitListener(queues = "${messaging.queue}")
    public void onEvent(OrderStatusChangedEvent event) {
        if (!statistics.handle(event)) {
            log.info("Ignored duplicate event {} -> {} for order {}", event.fromStatus(), event.toStatus(), event.orderId());
        }
    }
}
