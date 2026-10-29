package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.PublicMatchView;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.sim.RoundSimulator;
import com.tacticalarena.engine.validation.PublicProjection;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Plays a full match between two policies. Both decide simultaneously from the same public snapshot; neither
 * sees the other's current decision. Context is built only from public projections (the information barrier).
 */
public final class MatchRunner {
    private MatchRunner() {
    }

    /** @param ordersByRound the orders each side submitted, per round (revealable after full time) */
    public record PlayedMatch(MatchState finalState, List<RoundResult> rounds, PerTeam<List<ManagerOrders>> ordersByRound) {
    }

    public static PlayedMatch play(MatchState start, PerTeam<Policy> policies, EngineBalanceConfig config) {
        return play(start, policies, config, MatchState.ROUNDS);
    }

    /** Plays only the first {@code roundsToPlay} rounds (round-by-round play, D-078). */
    public static PlayedMatch play(MatchState start, PerTeam<Policy> policies, EngineBalanceConfig config, int roundsToPlay) {
        MatchState state = start;
        List<RoundObservation> history = new ArrayList<>();
        List<RoundResult> rounds = new ArrayList<>();
        List<ManagerOrders> blue = new ArrayList<>();
        List<ManagerOrders> red = new ArrayList<>();
        while (state.roundIndex() < Math.min(roundsToPlay, MatchState.ROUNDS)) {
            PublicMatchView view = PublicProjection.of(state);
            Map<TeamId, ManagerOrders> orders = new EnumMap<>(TeamId.class);
            for (TeamId team : TeamId.values()) {
                PolicyContext context = new PolicyContext(team, view, state.activeOrders().get(team), history);
                orders.put(team, policies.get(team).decide(context));
            }
            RoundResult result = RoundSimulator.simulateRound(state, orders, config);
            blue.add(orders.get(TeamId.BLUE));
            red.add(orders.get(TeamId.RED));
            rounds.add(result);
            history.add(new RoundObservation(result.publicSummary(), result.events(), result.replay()));
            state = result.nextState();
        }
        return new PlayedMatch(state, List.copyOf(rounds), PerTeam.of(List.copyOf(blue), List.copyOf(red)));
    }
}
