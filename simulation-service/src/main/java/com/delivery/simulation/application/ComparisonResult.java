package com.delivery.simulation.application;

import com.delivery.simulation.domain.engine.RunSummary;

import java.util.List;

/** Result of running one scenario with several strategies. */
public record ComparisonResult(String comparisonId, long seed, int orderCount, int courierCount, List<RunSummary> runs) {
}
