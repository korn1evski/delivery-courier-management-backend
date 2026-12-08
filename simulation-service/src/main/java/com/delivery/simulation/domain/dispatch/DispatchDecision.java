package com.delivery.simulation.domain.dispatch;

import java.util.List;

/**
 * Why an order went to a courier: which couriers each eligibility rule kept (Chain of Responsibility),
 * and the score the strategy gave each remaining courier (Strategy). Lower scores win.
 */
public record DispatchDecision(
        int minute,
        String strategy,
        List<EligibilityStep> steps,
        String scoreLabel,
        List<CandidateScore> scores,
        String chosenCourierId) {

    /** One link of the eligibility chain: couriers before the rule and those that passed it. */
    public record EligibilityStep(String rule, List<String> before, List<String> passed) {}

    public record CandidateScore(String courierId, double score) {}
}
