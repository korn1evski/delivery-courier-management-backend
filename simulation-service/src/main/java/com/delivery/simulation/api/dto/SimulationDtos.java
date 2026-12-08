package com.delivery.simulation.api.dto;

import com.delivery.simulation.application.SimulationConfig;
import com.delivery.simulation.domain.command.Commands;
import com.delivery.simulation.domain.dispatch.DispatchDecision;
import com.delivery.simulation.domain.dispatch.StrategyType;
import com.delivery.simulation.domain.engine.RunSummary;
import com.delivery.simulation.domain.engine.SimulationEvent;
import com.delivery.simulation.domain.engine.SimulationRun;
import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.SimOrder;
import com.delivery.simulation.domain.model.OrderKind;
import com.delivery.simulation.domain.model.VehicleType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

/** Request and response shapes of the REST API (presentation layer). */
public final class SimulationDtos {

    private SimulationDtos() {}

    public record ConfigRequest(
            @Min(1) @Max(500) Integer orderCount,
            @Min(1) @Max(100) Integer courierCount,
            @Min(10) @Max(1440) Integer durationMinutes,
            Long seed,
            @Min(5) @Max(100) Integer gridSize,
            StrategyType strategy,
            SimulationConfig.RoutingMode routingMode) {

        public SimulationConfig toConfig() {
            return new SimulationConfig(orderCount, courierCount, durationMinutes, seed, gridSize, strategy, routingMode);
        }
    }

    public record CompareRequest(@NotNull ConfigRequest config, List<StrategyType> strategies) {}

    public record CommandRequest(@NotNull Commands.Type type, @Min(1) @Max(1000) Integer minutes, Integer speed) {}

    public record PlaceOrderRequest(
            @NotNull OrderKind type,
            @Positive double weightKg,
            @NotNull @Valid PointDto pickup,
            @NotNull @Valid PointDto dropoff,
            boolean express) {}

    public record CancelResponse(String orderId, boolean accepted) {}

    public record HireCourierRequest(@NotNull VehicleType vehicle, @NotNull @Valid PointDto position) {}

    public record PointDto(double x, double y) {}

    public record CourierDto(String id, String name, String vehicle, PointDto position, String status,
                             String currentOrderId, int completedDeliveries, double totalKm) {
        static CourierDto of(Courier c) {
            return new CourierDto(c.getId(), c.getName(), c.getVehicle().name(),
                    new PointDto(c.getPosition().x(), c.getPosition().y()), c.getStatus().name(),
                    c.getCurrentOrderId(), c.getCompletedDeliveries(), Math.round(c.getTotalKm() * 100.0) / 100.0);
        }
    }

    public record OrderDto(String id, String externalId, String type, double weightKg, PointDto pickup, PointDto dropoff,
                           boolean express, boolean insured, String status, String courierId, int createdAt,
                           Integer assignedAt, Integer pickedUpAt, Integer deliveredAt, double costMdl,
                           DispatchDecision dispatch) {
        static OrderDto of(SimOrder o) {
            var s = o.getSpec();
            return new OrderDto(o.getId(), o.getExternalId(), s.kind().name(), s.weightKg(),
                    new PointDto(s.pickup().x(), s.pickup().y()), new PointDto(s.dropoff().x(), s.dropoff().y()),
                    s.express(), s.insured(), o.getStatus().name(), o.getCourierId(), s.createdAtMinute(),
                    o.getAssignedAt(), o.getPickedUpAt(), o.getDeliveredAt(), o.getCostMdl(), o.getDispatchDecision());
        }
    }

    public record RunSnapshot(String id, String comparisonId, long seed, int gridSize, int durationMinutes,
                              String routing, RunSummary summary, List<CourierDto> couriers, List<OrderDto> orders,
                              List<SimulationEvent> events, List<String> commands) {

        public static RunSnapshot of(SimulationRun run) {
            var scenario = run.getScenario();
            return new RunSnapshot(run.getId(), run.getComparisonId(), scenario.getSeed(), scenario.getGridSize(),
                    scenario.getDurationMinutes(), run.getRoutingName(), RunSummary.of(run),
                    run.getCouriers().stream().map(CourierDto::of).toList(),
                    run.getOrders().stream().map(OrderDto::of).toList(),
                    lastEvents(run.getEvents(), 200), run.getCommandHistory());
        }

        private static List<SimulationEvent> lastEvents(List<SimulationEvent> events, int max) {
            return events.size() <= max ? List.copyOf(events) : List.copyOf(events.subList(events.size() - max, events.size()));
        }
    }
}
