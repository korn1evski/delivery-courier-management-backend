package com.delivery.simulation.domain.routing;

/**
 * Adaptee #1: an existing grid calculator with its own API.
 * It works with coordinate arrays and returns "city blocks", not kilometres.
 */
public class GridDistanceCalculator {

    public double blocksBetween(double[] from, double[] to) {
        return Math.abs(from[0] - to[0]) + Math.abs(from[1] - to[1]);
    }
}
