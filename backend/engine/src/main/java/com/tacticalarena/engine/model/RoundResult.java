package com.tacticalarena.engine.model;

import java.util.List;

/** @param broadcast viewer-only staging of the round (D-076); never an input to policies or the lab */
public record RoundResult(
        MatchState nextState,
        List<MatchEvent> events,
        RoundSummary publicSummary,
        PrivateAudit privateAudit,
        List<ReplayFrame> replay,
        Broadcast broadcast) {
}
