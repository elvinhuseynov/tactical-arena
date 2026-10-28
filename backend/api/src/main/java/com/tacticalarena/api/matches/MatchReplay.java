package com.tacticalarena.api.matches;

import com.tacticalarena.engine.model.Broadcast;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.PublicMatchView;
import com.tacticalarena.engine.model.RoundSummary;

import java.util.List;

/**
 * A full match built only from public shapes: projections, recorded events, public summaries and the viewer's
 * broadcast track (D-076).
 * It structurally cannot carry orders, decisions or RNG state; those are served by {@link TacticalReveal}.
 *
 * @param kickoff the fixture before round 1 (names, positions and attributes of all 22 players)
 */
public record MatchReplay(String engineVersion, String balanceVersion, long seed, PublicMatchView kickoff,
                          List<Round> rounds) {

    /** @param after the public projection at the end of the round (score, energy, phase) */
    public record Round(RoundSummary summary, List<MatchEvent> events, Broadcast broadcast, PublicMatchView after) {
    }
}
