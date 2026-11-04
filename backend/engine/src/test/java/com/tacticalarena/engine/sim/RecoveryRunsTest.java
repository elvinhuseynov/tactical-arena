package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * D-086: after Blue loses the ball, who sprints back. Red has just won it; two Blue players press it; a Blue
 * centre-back, the striker and two midfielders were caught 20-25 m upfield; four Blue outfielders wait deep.
 */
class RecoveryRunsTest {
    private record Scene(Sim sim, Body centreBack, Body striker) {
    }

    private static Scene afterLoss(EngineBalanceConfig config, double ballX) {
        Sim sim = Scenes.cleared(config, TeamTactics.AfterRegain.SECURE);
        Body carrier = Scenes.player(sim, TeamId.RED, Position.CM, 0);
        Scenes.place(carrier, ballX, 5000);
        Scenes.possess(sim, carrier);
        sim.markRegain(TeamId.RED);
        Body cb = Scenes.player(sim, TeamId.BLUE, Position.CB, 0);
        Body st = Scenes.player(sim, TeamId.BLUE, Position.ST, 0);
        Scenes.place(cb, ballX + 25 * Scenes.M, 4000);
        Scenes.place(st, ballX + 26 * Scenes.M, 6000);
        List<Body> rest = Scenes.others(sim, TeamId.BLUE, List.of(cb, st));
        Scenes.place(rest.get(0), ballX - 3 * Scenes.M, 4600);
        Scenes.place(rest.get(1), ballX - 3 * Scenes.M, 5400);
        Scenes.place(rest.get(2), ballX + 20 * Scenes.M, 2000);
        Scenes.place(rest.get(3), ballX + 20 * Scenes.M, 8000);
        return new Scene(sim, cb, st);
    }

    @Test
    void anExposedCentreBackSprintsBackWhileTheStrikerJogs() {
        Scene s = afterLoss(Matches.MECHANICS_ON, 4000);
        Positioning.assignTargets(s.sim());
        assertTrue(s.centreBack().sprinting, "centre-back caught 25 m upfield with six behind the ball");
        assertFalse(s.striker().sprinting, "a striker in the same place is not urgent enough");
    }

    @Test
    void aPlayerOutOfEnergyJogs() {
        Scene s = afterLoss(Matches.MECHANICS_ON, 4000);
        s.centreBack().energy = 2000;
        Positioning.assignTargets(s.sim());
        assertFalse(s.centreBack().sprinting);
    }

    @Test
    void noUrgencyWhenTheBallIsLostHighAndTheDefenceIsSet() {
        Scene s = afterLoss(Matches.MECHANICS_ON, 8500);
        for (Body b : Scenes.others(s.sim(), TeamId.BLUE, List.of(s.centreBack(), s.striker()))) b.x = 2000;
        s.centreBack().x = 7000;
        s.striker().x = 9000;
        Positioning.assignTargets(s.sim());
        assertFalse(s.centreBack().sprinting);
    }

    @Test
    void theUrgeEndsWithTheRecoveryWindow() {
        Scene s = afterLoss(Matches.MECHANICS_ON, 4000);
        s.sim().t += (int) Matches.MECHANICS_ON.recovery().windowSeconds() + 1;
        Positioning.assignTargets(s.sim());
        assertFalse(s.centreBack().sprinting);
    }

    @Test
    void switchedOffNobodySprintsBack() {
        EngineBalanceConfig.Recovery r = Matches.MECHANICS_ON.recovery();
        EngineBalanceConfig off = Scenes.with(Matches.MECHANICS_ON, new EngineBalanceConfig.Recovery(0, r.threshold(), r.cover(),
                r.minMeters(), r.minEnergy(), r.roleDefender(), r.roleHolding(), r.roleMidfield(), r.roleAttacker()));
        Scene s = afterLoss(off, 4000);
        Positioning.assignTargets(s.sim());
        assertFalse(s.centreBack().sprinting);
    }
}
