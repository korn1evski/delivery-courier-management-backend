package com.delivery.statistics.infrastructure.config;

import com.delivery.statistics.application.StatisticsService;
import com.delivery.statistics.application.StatisticsStore;
import com.delivery.statistics.domain.report.ReportFactory;
import com.delivery.statistics.infrastructure.persistence.JpaStatisticsStore;
import com.delivery.statistics.infrastructure.persistence.EventLogJpaRepository;
import com.delivery.statistics.infrastructure.persistence.OrderFactJpaRepository;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StatisticsConfiguration {

    @Bean
    TopicExchange deliveryEventsExchange(@Value("${messaging.exchange}") String exchange) {
        return new TopicExchange(exchange, true, false);
    }

    @Bean
    Queue statisticsQueue(@Value("${messaging.queue}") String queue) {
        return new Queue(queue, true);
    }

    @Bean
    Binding statisticsBinding(Queue statisticsQueue, TopicExchange deliveryEventsExchange,
                              @Value("${messaging.routing-key}") String routingKey) {
        return BindingBuilder.bind(statisticsQueue).to(deliveryEventsExchange).with(routingKey);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        // Use the listener method's parameter type, not the publisher's class name in the message header.
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }

    @Bean
    StatisticsStore statisticsStore(OrderFactJpaRepository facts, EventLogJpaRepository events) {
        return new JpaStatisticsStore(facts, events);
    }

    @Bean
    StatisticsService statisticsService(StatisticsStore store) {
        return new StatisticsService(store, new ReportFactory());
    }
}
