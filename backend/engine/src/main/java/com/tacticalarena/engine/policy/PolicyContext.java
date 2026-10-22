package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.PublicMatchView;
import com.tacticalarena.engine.model.TeamId;

import java.util.List;

/**
 * Everything a policy may know: exactly what a human manager could see. It deliberately has no access to
 * MatchState, the opponent's orders, the RNG state or the private audit (04_BUILD_PLAN TA-015, P0 list).
 *
 * @param ownOrders the deciding team's own active orders (a manager always knows their own plan)
 * @param history   public observations of every completed round, oldest first
 */
public record PolicyContext(TeamId team, PublicMatchView view, ManagerOrders ownOrders, List<RoundObservation> history) {
    public PolicyContext {
        history = List.copyOf(history);
    }

    public TeamId opponent() {
        return team.opponent();
    }

    /** The same view, but with only the observation from {@code roundsAgo} rounds back (0 = the latest). */
    public PolicyContext singleRound(int roundsAgo) {
        return new PolicyContext(team, view, ownOrders, List.of(history.get(history.size() - 1 - roundsAgo)));
    }

    /** The most recent {@code rounds} observations (fewer early in the match). */
    public List<RoundObservation> recent(int rounds) {
        return history.subList(Math.max(0, history.size() - rounds), history.size());
    }
}
