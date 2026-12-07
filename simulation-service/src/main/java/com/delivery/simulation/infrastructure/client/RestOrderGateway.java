package com.delivery.simulation.infrastructure.client;

import com.delivery.simulation.domain.engine.OrderAction;
import com.delivery.simulation.domain.engine.OrderGateway;
import com.delivery.simulation.domain.model.OrderSpec;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Implements the domain's {@link OrderGateway} port with synchronous REST calls to order-service.
 * HTTP 409 (Conflict) means order-service's State pattern rejected the transition.
 */
public class RestOrderGateway implements OrderGateway {

    private final RestClient client;

    public RestOrderGateway(RestClient client) {
        this.client = client;
    }

    record CreateOrderRequest(String runId, String comparisonId, String strategy, String simulationOrderId,
                              String type, double weightKg, double pickupX, double pickupY,
                              double dropoffX, double dropoffY, double routeKm, boolean express, boolean insured,
                              int minute) {}

    record OrderResponse(String id, String status) {}

    record ActionRequest(String action, int minute, String courierId, Double costMdl) {}

    @Override
    public String createOrder(RunInfo run, OrderSpec spec, double routeKm, int minute) {
        CreateOrderRequest body = new CreateOrderRequest(run.runId(), run.comparisonId(), run.strategy(), spec.id(),
                spec.kind().name(), spec.weightKg(), spec.pickup().x(), spec.pickup().y(),
                spec.dropoff().x(), spec.dropoff().y(), Math.round(routeKm * 100.0) / 100.0,
                spec.express(), spec.insured(), minute);
        OrderResponse response;
        try {
            response = client.post()
                    .uri("/api/orders")
                    .body(body)
                    .retrieve()
                    .body(OrderResponse.class);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.BAD_REQUEST) {
                // order-service rejected the order (Factory Method rules, e.g. food over 5 kg).
                ProblemDetail problem = e.getResponseBodyAs(ProblemDetail.class);
                throw new IllegalArgumentException(problem != null && problem.getDetail() != null
                        ? problem.getDetail() : "order-service rejected the order");
            }
            throw e;
        }
        if (response == null) {
            throw new IllegalStateException("order-service returned no body when creating " + spec.id());
        }
        return response.id();
    }

    @Override
    public boolean apply(String externalOrderId, OrderAction action, int minute, String courierId, Double costMdl) {
        try {
            client.post()
                    .uri("/api/orders/{id}/actions", externalOrderId)
                    .body(new ActionRequest(action.name(), minute, courierId, costMdl))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                return false;
            }
            throw e;
        }
    }
}
