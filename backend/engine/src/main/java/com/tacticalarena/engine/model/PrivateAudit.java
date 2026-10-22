package com.tacticalarena.engine.model;

import java.util.List;

/** SERVER/DEBUG ONLY. Explains why each possession decision was made. Never send to a client mid-match. */
public record PrivateAudit(
        PerTeam<ManagerOrders> ordersUsed,
        long rngStateStart,
        long rngStateEnd,
        String configVersion,
        String configHash,
        List<DecisionTrace> decisions) {

    /** @param executionProbability probability the chosen action succeeds; {@code roll} below it means success */
    public record DecisionTrace(String eventId, String actorId, List<OptionScore> options, int chosenIndex,
                                double executionProbability, double roll) {
    }

    public record OptionScore(String label, double utility, double choiceProbability) {
    }
}
