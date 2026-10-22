package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.ReplayFrame;
import com.tacticalarena.engine.model.RoundSummary;

import java.util.List;

/** What both managers could watch after a round: the public summary, event log and replay. */
public record RoundObservation(RoundSummary summary, List<MatchEvent> events, List<ReplayFrame> replay) {
}
