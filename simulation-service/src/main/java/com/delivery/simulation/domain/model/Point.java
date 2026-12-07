package com.delivery.simulation.domain.model;

/** A position on the simulated city grid, measured in grid cells. */
public record Point(double x, double y) {

    private static final double EPSILON = 1e-9;

    public double manhattanCells(Point other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }

    public boolean sameAs(Point other) {
        return Math.abs(x - other.x) < EPSILON && Math.abs(y - other.y) < EPSILON;
    }
}
