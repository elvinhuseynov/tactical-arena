package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.model.Ball;
import com.tacticalarena.engine.model.Bench;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PendingRestart;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.Substitution;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.pitch.FormationSlot;
import com.tacticalarena.engine.pitch.Formations;
import com.tacticalarena.engine.tactics.OrderValidator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a side changes at the start of a round, before a ball is kicked: substitutions (D-094), moves between slots and
 * the formation's positions (D-093). Every player plays the position of the slot he stands in, so a change of shape
 * changes what he does, never his ratings. With no substitution, no move and the same formation the state is unchanged.
 */
final class Changes {
    private Changes() {
    }

    /** A substitution as made: {@code inId} took {@code slot}. */
    record Made(TeamId team, String outId, String inId, int slot) {
    }

    /** @param orders the standing plans once the changes are made: no substitutions or moves left to make */
    record Applied(MatchState state, PerTeam<ManagerOrders> orders, List<Made> made) {
    }

    static Applied apply(MatchState state, PerTeam<ManagerOrders> orders) {
        List<PlayerState> players = new ArrayList<>(state.players());
        PerTeam<Bench> benches = state.benches();
        List<Made> made = new ArrayList<>();
        Map<String, String> replaced = new HashMap<>();
        boolean moved = false;
        for (TeamId team : TeamId.values()) {
            ManagerOrders o = orders.get(team);
            Bench bench = benches.get(team);
            List<Bench.Player> available = new ArrayList<>(bench.players());
            for (Substitution s : o.substitutions()) {
                int at = indexOf(players, s.outId());
                PlayerState off = players.get(at);
                Bench.Player on = available.stream().filter(p -> p.id().equals(s.inId())).findFirst().orElseThrow();
                available.remove(on);
                players.set(at, new PlayerState(on.id(), on.name(), team, off.position(), off.slot(), off.role(), off.zone(),
                        off.x(), off.y(), 10000, on.attributes(), on.position()));
                replaced.put(off.id(), on.id());
                made.add(new Made(team, off.id(), on.id(), off.slot()));
            }
            if (!o.substitutions().isEmpty()) {
                int windows = bench.windows() + (state.roundIndex() == OrderValidator.HALF_TIME_ROUND ? 0 : 1);
                benches = benches.with(team, new Bench(available, bench.used() + o.substitutions().size(), windows));
            }
            if (o.lineup() != null) {
                moved = true;
                for (int i = 0; i < players.size(); i++) {
                    PlayerState p = players.get(i);
                    if (p.teamId() == team) players.set(i, inSlot(p, o.lineup().indexOf(p.id()), p.position(), p.role()));
                }
            }
            List<FormationSlot> slots = Formations.slots(o.formation());
            for (int i = 0; i < players.size(); i++) {
                PlayerState p = players.get(i);
                if (p.teamId() != team) continue;
                FormationSlot slot = slots.get(p.slot());
                if (p.position() != slot.position() || !p.role().equals(slot.role())) {
                    players.set(i, inSlot(p, p.slot(), slot.position(), slot.role()));
                }
            }
        }
        if (moved) {
            players.sort(Comparator.comparingInt((PlayerState p) -> p.teamId().ordinal()).thenComparingInt(PlayerState::slot));
        }
        PerTeam<ManagerOrders> standing = orders;
        for (TeamId team : TeamId.values()) {
            ManagerOrders o = orders.get(team);
            standing = standing.with(team, o.standing().withTargetedOrder(retarget(o.targetedOrder(), replaced, players)));
        }
        if (made.isEmpty() && !moved && standing.equals(state.activeOrders()) && players.equals(state.players())) {
            return new Applied(state, standing, made);
        }
        Ball ball = state.ball();
        if (ball.holderId() != null && replaced.containsKey(ball.holderId())) {
            ball = new Ball(ball.x(), ball.y(), replaced.get(ball.holderId()));
        }
        PendingRestart restart = state.pendingRestart();
        if (restart != null && replaced.containsKey(restart.takerId())) {
            restart = new PendingRestart(restart.restart(), replaced.get(restart.takerId()), restart.spotX(), restart.spotY());
        }
        MatchState next = new MatchState(state.engineVersion(), state.balanceVersion(), state.roundIndex(),
                state.simulatedSecond(), state.score(), ball, state.possessionTeamId(), players, standing,
                state.firstHalfKickoff(), state.rngState(), restart, benches);
        return new Applied(next, standing, made);
    }

    private static PlayerState inSlot(PlayerState p, int slot, com.tacticalarena.engine.model.Position position, String role) {
        return new PlayerState(p.id(), p.name(), p.teamId(), position, slot, role, p.zone(), p.x(), p.y(), p.energy(),
                p.attributes(), p.naturalPosition());
    }

    /**
     * An order aimed at a player who has just come off follows whoever replaced him; one aimed at a defender lapses if
     * its target no longer plays in defence.
     */
    private static TargetedOrder retarget(TargetedOrder order, Map<String, String> replaced, List<PlayerState> players) {
        if (order instanceof TargetedOrder.MarkPlayer m && replaced.containsKey(m.targetOpponentPlayerId())) {
            return new TargetedOrder.MarkPlayer(replaced.get(m.targetOpponentPlayerId()));
        }
        if (order instanceof TargetedOrder.TargetDefender d) {
            String id = replaced.getOrDefault(d.targetOpponentPlayerId(), d.targetOpponentPlayerId());
            boolean defender = players.stream().anyMatch(p -> p.id().equals(id) && p.position().isDefender());
            return defender ? new TargetedOrder.TargetDefender(id) : TargetedOrder.NONE;
        }
        return order;
    }

    private static int indexOf(List<PlayerState> players, String id) {
        for (int i = 0; i < players.size(); i++) {
            if (players.get(i).id().equals(id)) return i;
        }
        throw new IllegalArgumentException(id + " is not on the pitch");
    }
}
