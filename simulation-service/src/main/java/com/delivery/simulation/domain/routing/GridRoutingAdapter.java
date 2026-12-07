package com.delivery.simulation.domain.routing;

import com.delivery.simulation.domain.model.Point;

/**
 * ADAPTER pattern (adapter #1).
 *
 * <p>Problem: the simulation expects {@link RoutingService} (Points in, kilometres out), but the
 * grid calculator takes arrays and returns city blocks.
 *
 * <p>Solution: this adapter converts Points to arrays and blocks to kilometres, so dispatch and
 * movement code never depend on the calculator's API.
 */
public class GridRoutingAdapter implements RoutingService {

    private final GridDistanceCalculator calculator;
    private final double cellSizeKm;

    public GridRoutingAdapter(GridDistanceCalculator calculator, double cellSizeKm) {
        this.calculator = calculator;
        this.cellSizeKm = cellSizeKm;
    }

    @Override
    public double distanceKm(Point from, Point to) {
        double blocks = calculator.blocksBetween(new double[]{from.x(), from.y()}, new double[]{to.x(), to.y()});
        return blocks * cellSizeKm;
    }

    @Override
    public double cellSizeKm() {
        return cellSizeKm;
    }

    @Override
    public String name() {
        return "grid";
    }
}
