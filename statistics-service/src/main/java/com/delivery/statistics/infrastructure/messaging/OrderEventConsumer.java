package com.delivery.statistics.infrastructure.messaging;

import com.delivery.statistics.application.StatisticsService;
import com.delivery.statistics.domain.event.OrderStatusChangedEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** Subscriber side of the publish/subscribe link between order-service and statistics-service. */
@Component
public class OrderEventConsumer {

    private final StatisticsService statistics;

    public OrderEventConsumer(StatisticsService statistics) {
        this.statistics = statistics;
    }

    @RabbitListener(queues = "${messaging.queue}")
    public void onEvent(OrderStatusChangedEvent event) {
        statistics.handle(event);
    }
}
