package com.delivery.simulation.infrastructure.config;

import com.delivery.simulation.application.RunRepository;
import com.delivery.simulation.application.SimulationFacade;
import com.delivery.simulation.domain.engine.OrderGateway;
import com.delivery.simulation.infrastructure.client.RestOrderGateway;
import com.delivery.simulation.infrastructure.persistence.InMemoryRunRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Wires the framework-free domain and application layers to Spring.
 * Keeping Spring out of the domain is what makes the layers testable on their own.
 */
@Configuration
public class SimulationConfiguration {

    /** Short timeouts: a slow order-service must pause a run, not freeze the scheduler. */
    @Bean
    RestClient orderServiceClient(@Value("${order-service.url}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        return RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    @Bean
    OrderGateway orderGateway(RestClient orderServiceClient) {
        return new RestOrderGateway(orderServiceClient);
    }

    @Bean
    RunRepository runRepository() {
        return new InMemoryRunRepository();
    }

    @Bean
    SimulationFacade simulationFacade(RunRepository runRepository, OrderGateway orderGateway) {
        return new SimulationFacade(runRepository, orderGateway);
    }
}
