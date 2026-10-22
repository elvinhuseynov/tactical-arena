package com.tacticalarena.engine.model;

import java.util.List;

public record RoundResult(
        MatchState nextState,
        List<MatchEvent> events,
        RoundSummary publicSummary,
        PrivateAudit privateAudit,
        List<ReplayFrame> replay) {
}
