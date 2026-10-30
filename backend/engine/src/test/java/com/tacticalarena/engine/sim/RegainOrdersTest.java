package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.pitch.Pitch;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** D-088: COUNTER and SECURE read the situation instead of running a 12 s script. */
class RegainOrdersTest {
    private static final EngineBalanceConfig.RegainOrders ON = Matches.CONFIG.regainOrders();
    private static final EngineBalanceConfig SCRIPTED = Scenes.with(Matches.CONFIG, new EngineBalanceConfig.RegainOrders(0,
            ON.settledCover(), ON.restDefenceMin(), ON.secureOpportunity(), ON.escapeMargin()));

    /**
     * Blue has just won the ball 42 m from its own goal. Behind the ball: both centre-backs, both full-backs and two
     * central midfielders. Red is caught upfield (six outfielders in Blue's half) unless {@code redSettled}.
     */
    private static Sim justWon(EngineBalanceConfig config, TeamTactics.AfterRegain order, boolean redSettled) {
        Sim sim = Scenes.cleared(config, order);
        Body holder = Scenes.player(sim, TeamId.BLUE, Position.CM, 0);
        Scenes.place(holder, 4000, 5000);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.CB, 0), 1800, 4000);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.CB, 1), 1800, 6000);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.FB, 0), 2500, 1500);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.FB, 1), 2500, 8500);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.CM, 1), 3400, 4200);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.CM, 2), 3400, 5800);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.ST, 0), 6500, 5000);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.W, 0), 6000, 1500);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.W, 1), 6000, 8500);
        if (!redSettled) {
            List<Body> red = Scenes.others(sim, TeamId.RED, List.of());
            for (int i = 0; i < 6; i++) Scenes.place(red.get(i), 2600 + 300 * i, 1500 + 1300 * i);
        }
        Scenes.possess(sim, holder);
        sim.markRegain(TeamId.BLUE);
        return sim;
    }

    /** Targets of Blue's full-backs, then the number of Blue outfielders (not the holder) targeting a spot behind the ball. */
    private static double[] shape(Sim sim) {
        Positioning.assignTargets(sim);
        int behind = 0;
        for (Body b : sim.team(TeamId.BLUE)) {
            if (!b.keeper() && b != sim.holder && Pitch.rel(TeamId.BLUE, b.targetX) < sim.ballX) behind++;
        }
        return new double[]{Scenes.player(sim, TeamId.BLUE, Position.FB, 0).targetX,
                Scenes.player(sim, TeamId.BLUE, Position.FB, 1).targetX, behind};
    }

    @Test
    void counterKeepsItsFullBacksHomeWhenTheyAreTheRestDefence() {
        double[] conditional = shape(justWon(Matches.CONFIG, TeamTactics.AfterRegain.COUNTER, false));
        double[] scripted = shape(justWon(SCRIPTED, TeamTactics.AfterRegain.COUNTER, false));
        assertTrue(conditional[2] >= ON.restDefenceMin(), "conditional COUNTER keeps " + conditional[2] + " behind the ball");
        for (int fb = 0; fb < 2; fb++) {
            assertTrue(conditional[fb] < scripted[fb] - 20 * Scenes.M, "full-back " + fb + ": conditional target "
                    + conditional[fb] + ", scripted " + scripted[fb] + " (the script pushes him 25 m regardless)");
        }
    }

    @Test
    void counterStopsOnceTheOpponentHasSettled() {
        assertTrue(justWon(Matches.CONFIG, TeamTactics.AfterRegain.COUNTER, false).inRegainMode(TeamId.BLUE));
        assertFalse(justWon(Matches.CONFIG, TeamTactics.AfterRegain.COUNTER, true).inRegainMode(TeamId.BLUE),
                "with ten Red outfielders back there is nothing left to counter");
        assertTrue(justWon(SCRIPTED, TeamTactics.AfterRegain.COUNTER, true).inRegainMode(TeamId.BLUE), "the script runs 12 s regardless");
    }

    @Test
    void secureEscapesOnlyThroughOptionsNearlyAsSafeAsTheSafest() {
        EngineBalanceConfig.Transitions t = Matches.CONFIG.transitions();
        EngineBalanceConfig noEscape = Scenes.with(Matches.CONFIG, new EngineBalanceConfig.Transitions(t.chaseWeight(),
                t.sideMeters(), t.chasePaceMin(), t.chasePaceMax(), t.localRadiusMeters(), t.supportLaneOpen(), t.perPlayer(),
                t.cap(), 0, t.secureEscapeSeconds()));
        List<Option> with = pressedNearOwnGoal(Matches.CONFIG);
        List<Option> without = pressedNearOwnGoal(noEscape);
        // The reference is the safest pass or carry: a clearance's success is winning a loose ball, not keeping it.
        double safest = with.stream().filter(o -> o.kind().isPass() || o.kind() == Option.Kind.CARRY_ADVANCE
                || o.kind() == Option.Kind.CARRY_RETAIN).mapToDouble(Option::success).max().orElseThrow();
        boolean someRelief = false;
        assertEquals(without.size(), with.size());
        for (int i = 0; i < with.size(); i++) {
            Option a = with.get(i);
            Option b = without.get(i);
            assertEquals(b.success(), a.success(), 1e-12, "escaping never changes success: " + a.label());
            boolean keeps = a.kind().isPass() || a.kind() == Option.Kind.CARRY_ADVANCE || a.kind() == Option.Kind.CARRY_RETAIN;
            if (!keeps || a.success() < safest - ON.escapeMargin()) {
                assertEquals(b.utility(), a.utility(), 1e-12, "a risky option, or one that gives the ball up, earns no escape bonus: " + a.label());
            } else if (a.utility() > b.utility() + 1e-9) {
                someRelief = true;
            }
        }
        assertTrue(someRelief, "a safe option out of pressure is preferred");
    }

    /** Blue has just won the ball 15 m from its own goal with two Red players on top of the holder. */
    private static List<Option> pressedNearOwnGoal(EngineBalanceConfig config) {
        Sim sim = justWon(config, TeamTactics.AfterRegain.SECURE, false);
        Body holder = sim.holder;
        Scenes.place(holder, 1500, 5000);
        Scenes.place(Scenes.player(sim, TeamId.RED, Position.ST, 0), 1500 + 2 * Scenes.M, 5000);
        Scenes.place(Scenes.player(sim, TeamId.RED, Position.CM, 0), 1500, 5000 + 300);
        Scenes.possess(sim, holder);
        return Options.generate(sim, holder);
    }
}
