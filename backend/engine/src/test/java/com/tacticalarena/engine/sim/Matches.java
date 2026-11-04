package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

final class Matches {
    static final EngineBalanceConfig CONFIG = EngineBalanceConfig.defaults();

    /**
     * The defaults with the D-085 overload, D-086 recovery runs and D-087 exposure switched on at their balance-0.7.4
     * values. Balance-0.8.0 (D-096) has them off; the tests of those mechanics use this.
     */
    static final EngineBalanceConfig MECHANICS_ON = mechanicsOn(CONFIG);

    private static EngineBalanceConfig mechanicsOn(EngineBalanceConfig c) {
        EngineBalanceConfig.Transitions t = c.transitions();
        EngineBalanceConfig.Recovery r = c.recovery();
        EngineBalanceConfig.Exposure e = c.exposure();
        c = Scenes.with(c, new EngineBalanceConfig.Transitions(0.4, t.sideMeters(), t.chasePaceMin(), t.chasePaceMax(),
                t.localRadiusMeters(), t.supportLaneOpen(), 0.3, t.cap(), t.secureEscape(), t.secureEscapeSeconds()));
        c = Scenes.with(c, new EngineBalanceConfig.Recovery(10, r.threshold(), r.cover(), r.minMeters(), r.minEnergy(),
                r.roleDefender(), r.roleHolding(), r.roleMidfield(), r.roleAttacker()));
        return Scenes.with(c, new EngineBalanceConfig.Exposure(e.coverNeeded(), 0.6, 0.6, e.opportunityMaxRelX()));
    }

    private Matches() {
    }

    static MatchState mirroredFixture(long seed) {
        return Squads.createFixture(new FixtureOptions(Archetype.BALANCED, Archetype.BALANCED,
                FormationId.F_4_3_3, FormationId.F_4_3_3, seed));
    }

    /** Plays {@code rounds} rounds, submitting the given orders in round one only (they must persist). */
    static List<RoundResult> play(MatchState start, Map<TeamId, ManagerOrders> firstOrders, int rounds) {
        List<RoundResult> results = new ArrayList<>();
        MatchState state = start;
        for (int r = 0; r < rounds; r++) {
            RoundResult result = RoundSimulator.simulateRound(state, r == 0 ? firstOrders : Map.of(), CONFIG);
            results.add(result);
            state = result.nextState();
        }
        return results;
    }

    static List<RoundResult> fullMatch(long seed) {
        return play(mirroredFixture(seed), Map.of(), MatchState.ROUNDS);
    }

    /** Orders for one team with a single tactic changed from the defaults, everything else held equal. */
    static Map<TeamId, ManagerOrders> withTactics(MatchState state, TeamId team, UnaryOperator<TeamTactics> change) {
        Map<TeamId, ManagerOrders> orders = new EnumMap<>(TeamId.class);
        ManagerOrders current = state.activeOrders().get(team);
        orders.put(team, current.withTactics(change.apply(current.tactics())));
        return orders;
    }

    static TeamTactics buildUp(TeamTactics t, TeamTactics.BuildUp v) {
        return new TeamTactics(v, t.defensivePosture(), t.attackFocus(), t.defensiveWidth(), t.afterRegain());
    }

    static TeamTactics posture(TeamTactics t, TeamTactics.DefensivePosture v) {
        return new TeamTactics(t.buildUp(), v, t.attackFocus(), t.defensiveWidth(), t.afterRegain());
    }

    static TeamTactics focus(TeamTactics t, TeamTactics.AttackFocus v) {
        return new TeamTactics(t.buildUp(), t.defensivePosture(), v, t.defensiveWidth(), t.afterRegain());
    }

    static TeamTactics width(TeamTactics t, TeamTactics.DefensiveWidth v) {
        return new TeamTactics(t.buildUp(), t.defensivePosture(), t.attackFocus(), v, t.afterRegain());
    }

    static TeamTactics regain(TeamTactics t, TeamTactics.AfterRegain v) {
        return new TeamTactics(t.buildUp(), t.defensivePosture(), t.attackFocus(), t.defensiveWidth(), v);
    }
}
