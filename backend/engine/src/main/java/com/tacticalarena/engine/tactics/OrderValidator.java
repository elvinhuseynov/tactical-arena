package com.tacticalarena.engine.tactics;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.Bench;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.Substitution;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Strict validation; orders arriving from a client are untrusted. */
public final class OrderValidator {
    /** Round index at whose start the second half kicks off; substituting then uses no window (D-094). */
    public static final int HALF_TIME_ROUND = MatchState.HALF_TIME_SECONDS / MatchState.ROUND_SECONDS;

    private OrderValidator() {
    }

    public static void validate(ManagerOrders orders, TeamId team, MatchState state) {
        validate(orders, team, state, EngineBalanceConfig.defaults().substitutions());
    }

    public static void validate(ManagerOrders orders, TeamId team, MatchState state, EngineBalanceConfig.Substitutions rules) {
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
        Set<String> eleven = substitutions(orders.substitutions(), team, state, rules);
        if (orders.lineup() != null) lineup(orders.lineup(), eleven, team, state);
    }

    /** Checks the substitutions (D-094) and returns the ids on the pitch once they are made, in pitch order. */
    private static Set<String> substitutions(List<Substitution> subs, TeamId team, MatchState state,
                                             EngineBalanceConfig.Substitutions rules) {
        Map<String, PlayerState> onPitch = state.players().stream().filter(p -> p.teamId() == team)
                .collect(Collectors.toMap(PlayerState::id, Function.identity(), (a, b) -> a, java.util.LinkedHashMap::new));
        Set<String> eleven = new LinkedHashSet<>(onPitch.keySet());
        if (subs.isEmpty()) return eleven;
        Bench bench = state.benches().get(team);
        if (state.roundIndex() == 0) throw new IllegalArgumentException("Substitutions are made between rounds, not before kick-off");
        if (bench.used() + subs.size() > rules.max()) {
            throw new IllegalArgumentException("No substitutions left: at most " + rules.max() + " per match");
        }
        if (state.roundIndex() != HALF_TIME_ROUND && bench.windows() >= rules.windows()) {
            throw new IllegalArgumentException("No substitution windows left: at most " + rules.windows() + ", half-time not counted");
        }
        Set<String> out = new HashSet<>();
        Set<String> in = new HashSet<>();
        for (Substitution s : subs) {
            if (s == null || s.outId() == null || s.inId() == null) throw new IllegalArgumentException("Invalid substitution");
            PlayerState off = onPitch.get(s.outId());
            if (off == null) throw new IllegalArgumentException(s.outId() + " is not on the pitch for this side");
            Optional<Bench.Player> on = bench.players().stream().filter(p -> p.id().equals(s.inId())).findFirst();
            if (on.isEmpty()) throw new IllegalArgumentException(s.inId() + " is not on this side's bench");
            if (!out.add(s.outId()) || !in.add(s.inId())) {
                throw new IllegalArgumentException("Each player can be part of only one substitution");
            }
            if (off.isGoalkeeper() != on.get().isGoalkeeper()) {
                throw new IllegalArgumentException("A goalkeeper can only be replaced by a goalkeeper");
            }
            eleven.remove(s.outId());
            eleven.add(s.inId());
        }
        return eleven;
    }

    /** D-093: the eleven after the substitutions, each once, in slot order with the keeper in goal. */
    private static void lineup(List<String> lineup, Set<String> eleven, TeamId team, MatchState state) {
        String message = "The lineup must name the eleven on the pitch, each once, with the keeper in goal";
        if (lineup.size() != 11 || new HashSet<>(lineup).size() != 11 || !eleven.containsAll(lineup)) {
            throw new IllegalArgumentException(message);
        }
        Set<String> keepers = new HashSet<>();
        state.players().stream().filter(p -> p.teamId() == team && p.isGoalkeeper()).forEach(p -> keepers.add(p.id()));
        state.benches().get(team).players().stream().filter(Bench.Player::isGoalkeeper).forEach(p -> keepers.add(p.id()));
        if (!keepers.contains(lineup.get(0))) throw new IllegalArgumentException(message);
    }

    private static PlayerState opponentTarget(String id, TeamId team, MatchState state) {
        return state.players().stream()
                .filter(p -> p.id().equals(id) && p.teamId() != team)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Target must be an opponent on pitch"));
    }
}
