package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.model.TeamTactics.AfterRegain;
import com.tacticalarena.engine.model.TeamTactics.AttackFocus;
import com.tacticalarena.engine.model.TeamTactics.BuildUp;
import com.tacticalarena.engine.model.TeamTactics.DefensivePosture;
import com.tacticalarena.engine.model.TeamTactics.DefensiveWidth;

import java.util.Optional;

/**
 * Reads the opponent's observable style from the last two rounds and answers it with ordinary football
 * reasoning (beat a high line in behind, go long against a press, press a short build-up, mark the main
 * threat). The thresholds are a policy's judgement, not engine rules, and it never sees hidden orders.
 */
public final class ObservationalCounterPolicy implements Policy {
    private static final int WINDOW = 2;
    // Perception scales, set at the midpoints of what each opponent setting looks like against a passive side
    // under balance-0.4.0 (a human learns these by watching). They are judgement thresholds, not engine rules.
    private static final double LOW_LINE_M = 19.3;
    private static final double HIGH_LINE_M = 29.5;
    private static final double HIGH_PRESSURE = 1.14;
    private static final double SHORT_PASSING_M = 20.7;
    private static final double LONG_PASSING_M = 25.4;
    private static final double FLANK_SHARE = 0.30;
    private static final double CENTRAL_SHARE = 0.58;
    private static final double WIDE_SHARE = 0.50;

    @Override
    public String name() {
        return "COUNTER";
    }

    @Override
    public ManagerOrders decide(PolicyContext ctx) {
        ManagerOrders own = ctx.ownOrders();
        Optional<String> slowest = Observations.slowestOpponentDefender(ctx);
        if (ctx.history().isEmpty()) {
            return new ManagerOrders(own.formation(), own.tactics(),
                    slowest.<TargetedOrder>map(TargetedOrder.TargetDefender::new).orElse(TargetedOrder.NONE));
        }
        double lineM = Observations.opponentLineDepthM(ctx, WINDOW);
        double pressure = Observations.pressureOnOurPasses(ctx, WINDOW);
        double theirPassM = Observations.opponentPassLengthM(ctx, WINDOW);
        double[] lanes = Observations.opponentAttackLanes(ctx, WINDOW);
        TeamTactics t = own.tactics();

        BuildUp buildUp = pressure > HIGH_PRESSURE || lineM > HIGH_LINE_M ? BuildUp.DIRECT
                : lineM < LOW_LINE_M ? BuildUp.SHORT : BuildUp.MIXED;
        AfterRegain regain = lineM > HIGH_LINE_M ? AfterRegain.COUNTER : AfterRegain.SECURE;
        DefensivePosture posture = Double.isNaN(theirPassM) ? t.defensivePosture()
                : theirPassM > LONG_PASSING_M ? DefensivePosture.LOW
                : theirPassM < SHORT_PASSING_M ? DefensivePosture.HIGH : DefensivePosture.MID;
        // They attack down their left → their left side is committed forward → attack our right, and vice versa.
        AttackFocus focus = lanes[0] > FLANK_SHARE ? AttackFocus.RIGHT : lanes[2] > FLANK_SHARE ? AttackFocus.LEFT : AttackFocus.BALANCED;
        DefensiveWidth width = lanes[1] > CENTRAL_SHARE ? DefensiveWidth.NARROW
                : lanes[0] + lanes[2] > WIDE_SHARE ? DefensiveWidth.WIDE : DefensiveWidth.BALANCED;

        TargetedOrder targeted = Observations.opponentMainThreat(ctx, WINDOW, 0.35)
                .<TargetedOrder>map(TargetedOrder.MarkPlayer::new)
                .or(() -> slowest.map(TargetedOrder.TargetDefender::new))
                .orElse(TargetedOrder.NONE);
        return new ManagerOrders(own.formation(), new TeamTactics(buildUp, posture, focus, width, regain), targeted);
    }
}
