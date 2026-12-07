package com.delivery.orders.infrastructure.config;

import com.delivery.orders.application.OrderApplicationService;
import com.delivery.orders.application.OrderRepository;
import com.delivery.orders.domain.event.OrderEventPublisher;
import com.delivery.orders.domain.factory.OrderCreators;
import com.delivery.orders.domain.pricing.PricingService;
import com.delivery.orders.infrastructure.listeners.LateDeliveryNotifier;
import com.delivery.orders.infrastructure.listeners.OrderHistoryListener;
import com.delivery.orders.infrastructure.listeners.RabbitEventForwarder;
import com.delivery.orders.infrastructure.persistence.JpaOrderRepositoryAdapter;
import com.delivery.orders.infrastructure.persistence.OrderHistoryJpaRepository;
import com.delivery.orders.infrastructure.persistence.OrderJpaRepository;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** Wires domain and application objects; registers the Observer listeners. */
@Configuration
public class OrderConfiguration {

    @Bean
    OrderCreators orderCreators() {
        return new OrderCreators();
    }

    @Bean
    PricingService pricingService() {
        return new PricingService();
    }

    @Bean
    OrderRepository orderRepository(OrderJpaRepository jpa, OrderCreators creators) {
        return new JpaOrderRepositoryAdapter(jpa, creators);
    }

    @Bean
    TopicExchange deliveryEventsExchange(@Value("${messaging.exchange}") String exchange) {
        return new TopicExchange(exchange, true, false);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    OrderEventPublisher orderEventPublisher(OrderHistoryJpaRepository history, RabbitTemplate rabbit,
                                            @Value("${messaging.exchange}") String exchange,
                                            @Value("${messaging.routing-key}") String routingKey) {
        return new OrderEventPublisher(List.of(
                new OrderHistoryListener(history),
                new RabbitEventForwarder(rabbit, exchange, routingKey),
                new LateDeliveryNotifier()));
    }

    @Bean
    OrderApplicationService orderApplicationService(OrderCreators creators, PricingService pricing,
                                                    OrderRepository repository, OrderEventPublisher publisher) {
        return new OrderApplicationService(creators, pricing, repository, publisher);
    }
}
