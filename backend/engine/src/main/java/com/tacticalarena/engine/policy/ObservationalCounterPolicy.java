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
 * Reads the opponent's observable style and answers it with ordinary football reasoning (beat a high line in
 * behind, go long against a press, press a short build-up, mark the main threat). It changes a setting only when
 * both of the last two rounds agree (so it does not chase noise), and lets the scoreline take over late. The
 * thresholds are a policy's judgement, not engine rules, and it never sees hidden orders.
 */
public final class ObservationalCounterPolicy implements Policy {
    private static final int WINDOW = 2;
    private static final int LATE_ROUNDS = 6;
    // Perception scales, set at the midpoints of what each opponent setting looks like against a passive side
    // under balance-0.6.5, measured by `lab scales` (a human learns these by watching). They are judgement
    // thresholds, not engine rules.
    private static final double LOW_LINE_M = 24.1;
    private static final double HIGH_LINE_M = 30.75;
    private static final double HIGH_PRESSURE = 0.86;
    private static final double SHORT_PASSING_M = 18.7;
    private static final double LONG_PASSING_M = 22.6;
    private static final double FLANK_SHARE = 0.41;
    private static final double CENTRAL_SHARE = 0.58;
    private static final double WIDE_SHARE = 0.58;

    @Override
    public String name() {
        return "COUNTER";
    }

    /** One round's reading of the opponent; a null field means that round gave no usable evidence for it. */
    private record Reading(BuildUp buildUp, AfterRegain regain, DefensivePosture posture, AttackFocus focus,
                           DefensiveWidth width) {
    }

    private static Reading read(PolicyContext oneRound) {
        double lineM = Observations.opponentLineDepthM(oneRound, 1);
        double pressure = Observations.pressureOnOurPasses(oneRound, 1);
        double theirPassM = Observations.opponentPassLengthM(oneRound, 1);
        double[] lanes = Observations.opponentAttackLanes(oneRound, 1);
        boolean lanesSeen = lanes[0] + lanes[1] + lanes[2] > 0;
        BuildUp buildUp = Double.isNaN(lineM) ? null
                : pressure > HIGH_PRESSURE || lineM > HIGH_LINE_M ? BuildUp.DIRECT
                : lineM < LOW_LINE_M ? BuildUp.SHORT : BuildUp.MIXED;
        AfterRegain regain = Double.isNaN(lineM) ? null : lineM > HIGH_LINE_M ? AfterRegain.COUNTER : AfterRegain.SECURE;
        DefensivePosture posture = Double.isNaN(theirPassM) ? null
                : theirPassM > LONG_PASSING_M ? DefensivePosture.LOW
                : theirPassM < SHORT_PASSING_M ? DefensivePosture.HIGH : DefensivePosture.MID;
        // They attack down their left → their left side is committed forward → attack our right, and vice versa.
        AttackFocus focus = !lanesSeen ? null
                : lanes[0] > FLANK_SHARE ? AttackFocus.RIGHT : lanes[2] > FLANK_SHARE ? AttackFocus.LEFT : AttackFocus.BALANCED;
        DefensiveWidth width = !lanesSeen ? null
                : lanes[1] > CENTRAL_SHARE ? DefensiveWidth.NARROW
                : lanes[0] + lanes[2] > WIDE_SHARE ? DefensiveWidth.WIDE : DefensiveWidth.BALANCED;
        return new Reading(buildUp, regain, posture, focus, width);
    }

    /** Hysteresis: change a setting only when both of the last two rounds point the same way. */
    private static <T> T agreed(T latest, T previous, T current) {
        return latest != null && latest == previous ? latest : current;
    }

    @Override
    public ManagerOrders decide(PolicyContext ctx) {
        ManagerOrders own = ctx.ownOrders();
        Optional<String> slowest = Observations.slowestOpponentDefender(ctx);
        if (ctx.history().isEmpty()) {
            return new ManagerOrders(own.formation(), own.tactics(),
                    slowest.<TargetedOrder>map(TargetedOrder.TargetDefender::new).orElse(TargetedOrder.NONE));
        }
        TeamTactics t = own.tactics();
        Reading latest = read(ctx.singleRound(0));
        Reading previous = ctx.history().size() > 1 ? read(ctx.singleRound(1)) : latest;
        BuildUp buildUp = agreed(latest.buildUp(), previous.buildUp(), t.buildUp());
        AfterRegain regain = agreed(latest.regain(), previous.regain(), t.afterRegain());
        DefensivePosture posture = agreed(latest.posture(), previous.posture(), t.defensivePosture());
        AttackFocus focus = agreed(latest.focus(), previous.focus(), t.attackFocus());
        DefensiveWidth width = agreed(latest.width(), previous.width(), t.defensiveWidth());

        // Late in the match the scoreline matters more than the opponent's style (visible to any manager).
        int goalDiff = ctx.view().score().get(ctx.team()) - ctx.view().score().get(ctx.opponent());
        if (ctx.view().roundIndex() >= LATE_ROUNDS && goalDiff < 0) {
            buildUp = BuildUp.DIRECT;
            regain = AfterRegain.COUNTER;
        } else if (ctx.view().roundIndex() >= LATE_ROUNDS && goalDiff > 0) {
            regain = AfterRegain.SECURE;
            width = DefensiveWidth.NARROW;
        }

        TargetedOrder targeted = Observations.opponentMainThreat(ctx, WINDOW, 0.35)
                .<TargetedOrder>map(TargetedOrder.MarkPlayer::new)
                .or(() -> slowest.map(TargetedOrder.TargetDefender::new))
                .orElse(TargetedOrder.NONE);
        return new ManagerOrders(own.formation(), new TeamTactics(buildUp, posture, focus, width, regain), targeted);
    }
}
