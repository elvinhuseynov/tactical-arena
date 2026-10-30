package com.tacticalarena.api.rooms;

import com.tacticalarena.api.matches.MatchReplay;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.api.matches.PlayRequest;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.PublicMatchView;
import com.tacticalarena.engine.model.TeamId;

import java.util.List;

/**
 * What one manager may see of his room. Built only from public shapes plus his own orders: the opponent's orders
 * never appear here, not even after full time (the reveal has its own endpoint). {@code sealed} only says whether
 * each side has locked orders for {@code nextRound}.
 *
 * @param squads    each side's squad (public, like the line-ups, D-005); null for a side not yet joined
 * @param kickoff   the fixture once both managers have joined, else null
 * @param rounds    rounds played so far from the requested one on (all by default), public shapes only
 * @param nextRound zero-based round the next orders are for; 10 at full time
 */
public record RoomView(String code, Phase phase, TeamId you, PerTeam<String> names, PerTeam<Archetype> squads,
                       PerTeam<String> formations, PublicMatchView kickoff,
                       List<MatchReplay.Round> rounds, int nextRound, PerTeam<Boolean> sealed,
                       List<PlayRequest.RoundOrders> yourOrders, String engineVersion, String balanceVersion, long seed) {

    public enum Phase { WAITING_FOR_OPPONENT, ORDERS, FULL_TIME }
}
