package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * D-087: the decision-maker weighs what a loss would leave behind and what a gain would open up, without changing
 * how likely the action is to succeed. Blue's midfielder passes forward to a teammate with one Red defender 6 m
 * goal-side of him.
 */
class ExposureTest {
    private static final EngineBalanceConfig.Exposure ON = Matches.MECHANICS_ON.exposure();
    private static final EngineBalanceConfig P2_OFF = Scenes.with(Matches.MECHANICS_ON,
            new EngineBalanceConfig.Exposure(ON.coverNeeded(), 0, 0, ON.opportunityMaxRelX()));

    private record Scene(Sim sim, Body holder, Body receiver, List<Body> teammates) {
    }

    private static Scene forwardPass(EngineBalanceConfig config, double fromX) {
        Sim sim = Scenes.cleared(config, TeamTactics.AfterRegain.SECURE);
        Body holder = Scenes.player(sim, TeamId.BLUE, Position.CM, 0);
        Body receiver = Scenes.player(sim, TeamId.BLUE, Position.CM, 1);
        Scenes.place(holder, fromX, 5000);
        Scenes.place(receiver, fromX + 15 * Scenes.M, 5000);
        Scenes.place(Scenes.player(sim, TeamId.RED, Position.CB, 0), fromX + 21 * Scenes.M, 5000);
        Scenes.possess(sim, holder);
        return new Scene(sim, holder, receiver, Scenes.others(sim, TeamId.BLUE, List.of(holder, receiver)));
    }

    /** The pass, with Blue's other outfielders deep behind it (covered) or caught far upfield (exposed). */
    private static Option[] coveredAndExposed(EngineBalanceConfig config, double fromX) {
        Scene s = forwardPass(config, fromX);
        Option covered = Scenes.pass(s.sim(), s.holder(), s.receiver());
        for (Body b : s.teammates()) b.x = 9300;
        Option exposed = Scenes.pass(s.sim(), s.holder(), s.receiver());
        return new Option[]{covered, exposed};
    }

    @Test
    void aForwardPassIsRiskierWhenFewTeammatesAreBehindIt() {
        Option[] o = coveredAndExposed(Matches.MECHANICS_ON, 5000);
        assertEquals(o[0].success(), o[1].success(), 1e-12, "exposure must not change how likely the pass is to arrive");
        assertTrue(o[1].utility() < o[0].utility() - 0.01, "covered " + o[0].utility() + ", exposed " + o[1].utility());
        Option[] off = coveredAndExposed(P2_OFF, 5000);
        assertEquals(off[0].utility(), off[1].utility(), 1e-9, "switched off, exposure is invisible at halfway");
    }

    @Test
    void exposureIsNotCountedTwiceWhereDepthAlreadyMakesALossDangerous() {
        Option[] mid = coveredAndExposed(Matches.MECHANICS_ON, 5000);
        Option[] deep = coveredAndExposed(Matches.MECHANICS_ON, 1200);
        double perRiskMid = (mid[0].utility() - mid[1].utility()) / (1 - mid[0].success());
        double perRiskDeep = (deep[0].utility() - deep[1].utility()) / (1 - deep[0].success());
        assertTrue(perRiskDeep < perRiskMid, "extra cost per unit of risk: deep " + perRiskDeep + ", halfway " + perRiskMid);
    }

    @Test
    void numbersAroundTheReceiverMakeTheSamePassMoreValuableButNotMoreLikely() {
        // Overload's effect on success (D-085) is switched off here so only the valuation can differ.
        EngineBalanceConfig.Transitions t = Matches.MECHANICS_ON.transitions();
        EngineBalanceConfig valuationOnly = Scenes.with(Matches.MECHANICS_ON, new EngineBalanceConfig.Transitions(t.chaseWeight(),
                t.sideMeters(), t.chasePaceMin(), t.chasePaceMax(), t.localRadiusMeters(), t.supportLaneOpen(), 0, t.cap(),
                t.secureEscape(), t.secureEscapeSeconds()));
        double[] u = new double[2];
        double[] p = new double[2];
        for (int k = 0; k < 2; k++) {
            Scene s = forwardPass(valuationOnly, 4000);
            Body rx = s.receiver();
            if (k == 0) {
                Scenes.place(s.teammates().get(0), rx.x + 3 * Scenes.M, 4000);
                Scenes.place(s.teammates().get(1), rx.x + 3 * Scenes.M, 6000);
            } else {
                Scenes.place(Scenes.player(s.sim(), TeamId.RED, Position.CB, 1), rx.x + 12 * Scenes.M, 4200);
                Scenes.place(Scenes.player(s.sim(), TeamId.RED, Position.FB, 0), rx.x + 13 * Scenes.M, 5900);
            }
            Option o = Scenes.pass(s.sim(), s.holder(), rx);
            u[k] = o.utility();
            p[k] = o.success();
        }
        assertEquals(p[0], p[1], 1e-12, "the pass is equally likely to arrive");
        assertTrue(u[0] > u[1] + 0.01, "3 v 1 " + u[0] + ", 1 v 3 " + u[1]);
    }
}
