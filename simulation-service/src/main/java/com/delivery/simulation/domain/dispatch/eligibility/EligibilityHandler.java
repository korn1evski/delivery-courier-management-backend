package com.delivery.simulation.domain.dispatch.eligibility;

import com.delivery.simulation.domain.dispatch.DispatchContext;
import com.delivery.simulation.domain.model.Courier;
import com.delivery.simulation.domain.model.OrderSpec;

import java.util.List;

/**
 * CHAIN OF RESPONSIBILITY pattern.
 *
 * <p>Problem: before a strategy chooses, couriers must pass several independent checks
 * (available, vehicle can carry the weight, route within vehicle range). Putting all checks in
 * every strategy duplicates code; one big method makes adding a rule risky.
 *
 * <p>Solution: each rule is a handler that filters the candidate list and passes the rest to the
 * next handler. Rules can be added, removed or reordered without touching the strategies.
 */
public abstract class EligibilityHandler {

    private EligibilityHandler next;

    /** Links the next handler and returns it, so chains read left to right. */
    public EligibilityHandler linkWith(EligibilityHandler next) {
        this.next = next;
        return next;
    }

    public List<Courier> filter(OrderSpec order, List<Courier> candidates, DispatchContext ctx) {
        List<Courier> remaining = apply(order, candidates, ctx);
        if (next == null || remaining.isEmpty()) {
            return remaining;
        }
        return next.filter(order, remaining, ctx);
    }

    protected abstract List<Courier> apply(OrderSpec order, List<Courier> candidates, DispatchContext ctx);

    /** Standard chain: availability → capacity → range. */
    public static EligibilityHandler defaultChain() {
        EligibilityHandler head = new AvailabilityHandler();
        head.linkWith(new CapacityHandler()).linkWith(new RangeHandler());
        return head;
    }
}
