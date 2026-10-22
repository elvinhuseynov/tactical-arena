package com.tacticalarena.engine.tactics;

import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;

/** Strict validation; orders arriving from a client are untrusted. */
public final class OrderValidator {
    private OrderValidator() {
    }

    public static void validate(ManagerOrders orders, TeamId team, MatchState state) {
        if (orders == null) throw new IllegalArgumentException("Orders must be present");
        if (orders.formation() == null) throw new IllegalArgumentException("Invalid formation");
        TeamTactics t = orders.tactics();
        if (t == null || t.buildUp() == null || t.defensivePosture() == null || t.attackFocus() == null
                || t.defensiveWidth() == null || t.afterRegain() == null) {
            throw new IllegalArgumentException("Invalid tactics");
        }
        TargetedOrder targeted = orders.targetedOrder();
        if (targeted == null) throw new IllegalArgumentException("Invalid targeted order");
        if (targeted instanceof TargetedOrder.MarkPlayer mark) {
            opponentTarget(mark.targetOpponentPlayerId(), team, state);
        } else if (targeted instanceof TargetedOrder.TargetDefender target) {
            PlayerState p = opponentTarget(target.targetOpponentPlayerId(), team, state);
            if (!p.position().isDefender()) {
                throw new IllegalArgumentException("Target of TARGET_DEFENDER must play as a defender");
            }
        }
    }

    private static PlayerState opponentTarget(String id, TeamId team, MatchState state) {
        return state.players().stream()
                .filter(p -> p.id().equals(id) && p.teamId() != team)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Target must be an opponent on pitch"));
    }
}
