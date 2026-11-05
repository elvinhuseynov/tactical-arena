package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.pitch.Pitch;

import java.util.ArrayList;
import java.util.List;

/**
 * TA-009: enumerate feasible possession actions and score how attractive each one is. Tactics only shape
 * preferences (passing distance, lane, urgency after a regain); success always comes from {@link Models}.
 */
final class Options {
    private Options() {
    }

    static List<Option> generate(Sim sim, Body h) {
        EngineBalanceConfig cfg = sim.config;
        TeamId team = h.team;
        ManagerOrders orders = sim.orders.get(team);
        TeamTactics tactics = orders.tactics();
        double pressure = sim.pressureOn(h);
        double line = Positioning.offsideLine(sim, team.opponent());
        double offsideLimit = Math.max(line, h.relX()) + cfg.offside().toleranceUnits();
        boolean inRegainWindow = sim.inRegainMode(team);
        EngineBalanceConfig.Transitions tr = cfg.transitions();
        boolean escaping = inRegainWindow && tactics.afterRegain() == TeamTactics.AfterRegain.SECURE && tr.secureEscape() > 0
                && sim.secondsSinceRegain(team) <= tr.secureEscapeSeconds();
        Context ctx = new Context(sim, h, tactics, orders.targetedOrder(), pressure, inRegainWindow, escaping);
        List<Option> options = new ArrayList<>();

        for (Body r : sim.team(team)) {
            if (r == h) continue;
            boolean beyond = r.relX() > Pitch.SIZE / 2.0 && r.relX() > offsideLimit;
            if (!beyond) addPass(ctx, options, r, line);
            // A runner can check a run that has drifted slightly offside; the pass then risks the flag (D-028).
            if (r.position().isRunner() && r.relX() <= offsideLimit + cfg.offside().runCheckUnits()) {
                addThroughBall(ctx, options, r, line);
            }
        }
        if (!h.keeper()) {
            addCrosses(ctx, options, offsideLimit);
            addCutBacks(ctx, options);
            addCarry(ctx, options, true);
            addCarry(ctx, options, false);
            double q = sim.chanceQualityFor(h, h.relX(), h.relY(), sim.shotPressureOn(h));
            if (q > 0) {
                EngineBalanceConfig.Choice c = cfg.choice();
                options.add(new Option(Option.Kind.SHOT, null, Pitch.rel(team, Pitch.SIZE), Pitch.rel(team, 5000),
                        Models.distanceToGoalM(h.relX(), h.relY()), 1, 0, 0, q, q, c.shotBias() + c.shotWeight() * q));
            }
        }
        if (h.relX() < 3000 && (pressure > 0.6 || h.keeper())) addClearance(ctx, options);
        if (h.relX() < 3000 && pressure > 0.6) addClearToTouch(ctx, options);
        if (options.isEmpty()) addCarry(ctx, options, false);
        if (escaping && cfg.regainOrders().conditional() != 0) return boundedEscape(ctx, options);
        return options;
    }

    /**
     * D-088: SECURE's first seconds after a regain. Passes and carries at most {@code escapeMargin} less likely to succeed
     * than the safest pass or carry earn Transitions.secureEscape × the pressure they relieve; riskier ones earn nothing,
     * so escaping never means gambling. Clearances are not the reference: their success is winning a loose ball, not
     * keeping it. Success probabilities are unchanged.
     */
    private static List<Option> boundedEscape(Context ctx, List<Option> options) {
        Sim sim = ctx.sim;
        double safest = options.stream().filter(Options::keepsTheBall).mapToDouble(Option::success).max().orElse(0);
        double margin = sim.config.regainOrders().escapeMargin();
        TeamId opponent = ctx.h.team.opponent();
        List<Option> out = new ArrayList<>(options.size());
        for (Option o : options) {
            if (!keepsTheBall(o) || o.success() < safest - margin) {
                out.add(o);
                continue;
            }
            Body onBall = o.receiver() == null ? ctx.h : o.receiver();
            double target = sim.pressureAt(opponent, o.toX(), o.toY(), onBall);
            double bonus = sim.config.transitions().secureEscape() * Math.max(0, ctx.pressure - target);
            out.add(new Option(o.kind(), o.receiver(), o.toX(), o.toY(), o.lengthM(), o.laneOpenness(), o.receiverPressure(),
                    o.nearestDefenderM(), o.chanceQuality(), o.success(), o.utility() + bonus, o.aerialWin()));
        }
        return out;
    }

    private static boolean keepsTheBall(Option o) {
        return o.kind().isPass() || o.kind() == Option.Kind.CARRY_ADVANCE || o.kind() == Option.Kind.CARRY_RETAIN;
    }

    /** @param escaping D-085: a SECURE side in its first seconds after winning the ball, which plays out of pressure first */
    private record Context(Sim sim, Body h, TeamTactics tactics, TargetedOrder targeted, double pressure,
                           boolean inRegainWindow, boolean escaping) {
    }

    /**
     * @param lossRelX       where the ball would most likely be lost if the action fails (team frame)
     * @param targetPressure pressure where the action takes the ball
     * @param onBall         who has the ball once the action is done (null when nobody in particular)
     */
    private static double utility(Context ctx, double fromRelX, double toRelX, double toRelY, double success,
                                  double danger, double lengthM, boolean isPass, double lossRelX, double targetPressure,
                                  Body onBall) {
        EngineBalanceConfig cfg = ctx.sim.config;
        EngineBalanceConfig.Choice c = cfg.choice();
        EngineBalanceConfig.Exposure ex = cfg.exposure();
        boolean conditional = cfg.regainOrders().conditional() != 0;
        boolean secure = ctx.inRegainWindow && ctx.tactics.afterRegain() == TeamTactics.AfterRegain.SECURE;
        double opportunity = onBall != null && (ex.opportunity() > 0 || conditional && secure)
                ? opportunity(ctx, onBall, fromRelX, toRelX, toRelY) : 0;
        double progress = c.progressPer10m() * ((toRelX - fromRelX) * Pitch.LENGTH_M / Pitch.SIZE) / 10;
        double safety = c.safety() * StrictMath.log(Math.max(success, 1e-6));
        if (ctx.inRegainWindow) {
            if (ctx.tactics.afterRegain() == TeamTactics.AfterRegain.COUNTER) progress *= 1 + c.counterProgressBoost();
            else if (!(conditional && opportunity >= cfg.regainOrders().secureOpportunity())) safety *= 1 + c.secureSafetyBoost();
        }
        if (ctx.escaping && !conditional) safety += cfg.transitions().secureEscape() * Math.max(0, ctx.pressure - targetPressure);
        double depth = Pitch.clamp((c.lossCostDepth() - lossRelX) / c.lossCostDepth(), 0, 1);
        // D-087: exposure only raises the danger that depth leaves out, so a deep loss is not counted twice.
        double lossDanger = ex.lossWeight() == 0 ? depth : 1 - (1 - depth) * (1 - ex.lossWeight() * exposure(ctx, lossRelX));
        double u = progress + safety + c.danger() * danger - c.lossCost() * (1 - success) * lossDanger;
        if (ex.opportunity() > 0) u += ex.opportunity() * opportunity;
        if (isPass) {
            double preferred = switch (ctx.tactics.buildUp()) {
                case SHORT -> c.preferredLengthShortM();
                case MIXED -> c.preferredLengthMixedM();
                case DIRECT -> c.preferredLengthDirectM();
            };
            u -= c.lengthPenaltyPer10m() * Math.abs(lengthM - preferred) / 10;
        }
        boolean inFocusLane = switch (ctx.tactics.attackFocus()) {
            case LEFT -> toRelY < 4000;
            case CENTER -> toRelY >= 4000 && toRelY <= 6000;
            case RIGHT -> toRelY > 6000;
            case BALANCED -> false;
        };
        if (inFocusLane) u += c.focusLane();
        return u;
    }

    /** D-087: how short the side on the ball is of Exposure.coverNeeded outfielders goal-side of a likely loss point. */
    private static double exposure(Context ctx, double lossRelX) {
        double need = ctx.sim.config.exposure().coverNeeded();
        return Pitch.clamp((need - ctx.sim.goalSideCount(ctx.h.team, lossRelX, ctx.h)) / need, 0, 1);
    }

    /**
     * D-087: 0–1 value of where a forward action leaves the ball, short of shooting range (chance quality covers that):
     * forwardness × the mean of the local numbers edge there and how short the opponent is of cover goal-side of it.
     */
    private static double opportunity(Context ctx, Body onBall, double fromRelX, double toRelX, double toRelY) {
        EngineBalanceConfig.Exposure ex = ctx.sim.config.exposure();
        if (toRelX >= ex.opportunityMaxRelX() || toRelX <= fromRelX) return 0;
        double forward = Math.min(1, (toRelX - fromRelX) * Pitch.LENGTH_M / Pitch.SIZE / 10);
        TeamId team = onBall.team;
        double numbers = Math.max(0, ctx.sim.localBalance(onBall, Pitch.rel(team, toRelX), Pitch.rel(team, toRelY)))
                / ctx.sim.config.transitions().cap();
        double opponentCover = ctx.sim.goalSideCount(team.opponent(), Pitch.SIZE - toRelX, null);
        double space = Pitch.clamp((ex.coverNeeded() - opponentCover) / ex.coverNeeded(), 0, 1);
        return forward * (0.5 * numbers + 0.5 * space);
    }

    private static boolean attacksTargetDefender(Context ctx, double absX, double absY) {
        if (!(ctx.targeted instanceof TargetedOrder.TargetDefender td)) return false;
        Body nearest = Positioning.nearest(ctx.sim.team(ctx.h.team.opponent()), absX, absY);
        return nearest.id().equals(td.targetOpponentPlayerId());
    }

    private static void addPass(Context ctx, List<Option> options, Body r, double line) {
        Sim sim = ctx.sim;
        Body h = ctx.h;
        EngineBalanceConfig.Passing p = sim.config.passing();
        double length = Pitch.meters(h.x, h.y, r.x, r.y);
        if (length > p.maxMeters() || length < 3) return;
        double dx = r.relX() - h.relX();
        double dy = Math.abs(r.y - h.y);
        Option.Kind kind = dy >= p.switchMinDy() && length >= 25 ? Option.Kind.PASS_SWITCH
                : length >= p.longMinMeters() ? Option.Kind.PASS_LONG
                : dx >= p.progressiveMinDx() ? Option.Kind.PASS_PROGRESSIVE
                : Option.Kind.PASS_SHORT;
        double openness = sim.laneOpenness(h, r.x, r.y);
        double receiverPressure = sim.pressureOn(r);
        double success = Models.pass(p, h, r, length, ctx.pressure, openness, receiverPressure, sim.localEdge(r, r.x, r.y));
        double aerialWin = 1;
        if (kind == Option.Kind.PASS_LONG || kind == Option.Kind.PASS_SWITCH) {
            Body challenger = Positioning.nearest(sim.team(h.team.opponent()).stream().filter(b -> !b.keeper()).toList(), r.x, r.y);
            if (challenger != null && Pitch.meters(challenger.x, challenger.y, r.x, r.y) <= p.aerialRadiusMeters()) {
                aerialWin = Models.sigmoid(p.aerialBias() + sim.config.setPieces().duelSkill()
                        * (r.heading() * r.fitness() - challenger.heading() * challenger.fitness()) / 20.0);
                success *= aerialWin;
            }
        }
        double danger = sim.chanceQualityFor(r, r.relX(), r.relY(), sim.shotPressureOn(r));
        double lookahead = sim.config.crossing().lookahead();
        double valued = lookahead > 0 ? Math.max(danger, lookahead * deliveryValue(sim, r, line)) : danger;
        double u = utility(ctx, h.relX(), r.relX(), r.relY(), success, valued, length, true, (h.relX() + r.relX()) / 2,
                receiverPressure, r);
        if (attacksTargetDefender(ctx, r.x, r.y)) u += sim.config.choice().targetDefender();
        options.add(new Option(kind, r, r.x, r.y, length, openness, receiverPressure, 0, danger, success, u, aerialWin));
    }

    private static final double BOX_HALF_WIDTH = 20.16 / Pitch.WIDTH_M * Pitch.SIZE;

    /**
     * D-082: from wide of the box in the final third, a cross to the near post, the penalty spot or the far post,
     * attacked by whichever onside teammate gets there first (runs start when the ball is struck).
     */
    private static void addCrosses(Context ctx, List<Option> options, double offsideLimit) {
        Sim sim = ctx.sim;
        Body h = ctx.h;
        EngineBalanceConfig.Crossing c = sim.config.crossing();
        if (h.relX() < c.minRelX() || Math.abs(h.relY() - 5000) <= BOX_HALF_WIDTH) return;
        for (double[] spot : crossSpots(h.relY())) {
            double x = Pitch.rel(h.team, spot[0]);
            double y = Pitch.rel(h.team, spot[1]);
            Body r = sim.firstTo(h.team, x, y, h, offsideLimit);
            if (r == null) continue;
            double length = Pitch.meters(h.x, h.y, x, y);
            double accuracy = sim.crossAccuracy(h, length, ctx.pressure);
            double duel = sim.crossDuel(r, x, y);
            double success = accuracy * duel;
            double header = sim.headerQualityAt(r, x, y);
            double u = utility(ctx, h.relX(), spot[0], spot[1], success, header, length, false, h.relX(), ctx.pressure, r)
                    + c.choiceBias();
            options.add(new Option(Option.Kind.CROSS, r, x, y, length, sim.laneOpenness(h, x, y),
                    sim.pressureAt(h.team.opponent(), x, y), 0, header, success, u, duel));
        }
    }

    /** Near post, penalty spot and far post (team frame) for a cross from {@code relY}'s side. */
    private static double[][] crossSpots(double relY) {
        double side = relY < 5000 ? -1 : 1;
        return new double[][]{{9450, 5000 + side * 500}, {8950, 5000}, {9450, 5000 - side * 700}};
    }

    /** Teammates a holder at (relX, relY) can cut the ball back to, as {@link #addCutBacks} offers them. */
    private static boolean cutBackTarget(Body holder, Body r) {
        return r != holder && !r.keeper() && r.relX() < holder.relX() - 200 && r.relX() >= 8000 && Math.abs(r.relY() - 5000) <= 1800;
    }

    /**
     * D-097: expected chance quality of the best delivery {@code r} would have from where he stands, as the cross and
     * cut-back options would value it if he had the ball now: accuracy × aerial duel × header quality for a cross,
     * pass success × shot quality for a cut-back; 0 where neither is possible. Reads only the current positions.
     */
    static double deliveryValue(Sim sim, Body r, double line) {
        EngineBalanceConfig cfg = sim.config;
        EngineBalanceConfig.Crossing c = cfg.crossing();
        double best = 0;
        double pressure = sim.pressureOn(r);
        if (r.relX() >= c.minRelX() && Math.abs(r.relY() - 5000) > BOX_HALF_WIDTH) {
            double limit = Math.max(line, r.relX()) + cfg.offside().toleranceUnits();
            for (double[] spot : crossSpots(r.relY())) {
                double x = Pitch.rel(r.team, spot[0]);
                double y = Pitch.rel(r.team, spot[1]);
                Body t = sim.firstTo(r.team, x, y, r, limit);
                if (t == null) continue;
                double value = sim.crossAccuracy(r, Pitch.meters(r.x, r.y, x, y), pressure) * sim.crossDuel(t, x, y)
                        * sim.headerQualityAt(t, x, y);
                best = Math.max(best, value);
            }
        }
        if (r.relX() >= c.cutBackMinRelX() && Math.abs(r.relY() - 5000) >= 1000) {
            for (Body t : sim.team(r.team)) {
                if (!cutBackTarget(r, t)) continue;
                double length = Pitch.meters(r.x, r.y, t.x, t.y);
                if (length < 3 || length > 25) continue;
                double tPressure = sim.pressureFromFront(t);
                double q = sim.chanceQualityFor(t, t.relX(), t.relY(), tPressure);
                if (q <= 0) continue;
                double success = Models.pass(cfg.passing(), r, t, length, pressure, sim.laneOpenness(r, t.x, t.y), tPressure,
                        sim.localEdge(t, t.x, t.y));
                best = Math.max(best, success * q);
            }
        }
        return best;
    }

    /** D-082: from near the byline, the ball cut back along the ground to a teammate arriving behind the holder. */
    private static void addCutBacks(Context ctx, List<Option> options) {
        Sim sim = ctx.sim;
        Body h = ctx.h;
        EngineBalanceConfig.Passing p = sim.config.passing();
        if (h.relX() < sim.config.crossing().cutBackMinRelX() || Math.abs(h.relY() - 5000) < 1000) return;
        for (Body r : sim.team(h.team)) {
            if (!cutBackTarget(h, r)) continue;
            double length = Pitch.meters(h.x, h.y, r.x, r.y);
            if (length < 3 || length > 25) continue;
            double receiverPressure = sim.pressureFromFront(r);
            double q = sim.chanceQualityFor(r, r.relX(), r.relY(), receiverPressure);
            if (q <= 0) continue;
            double openness = sim.laneOpenness(h, r.x, r.y);
            double success = Models.pass(p, h, r, length, ctx.pressure, openness, receiverPressure, sim.localEdge(r, r.x, r.y));
            double u = utility(ctx, h.relX(), r.relX(), r.relY(), success, q, length, true, (h.relX() + r.relX()) / 2,
                    receiverPressure, r);
            options.add(new Option(Option.Kind.CUT_BACK, r, r.x, r.y, length, openness, receiverPressure, 0, q, success, u));
        }
    }

    /** A pass into space behind the line, raced for by the runner and the nearest opponent. */
    private static void addThroughBall(Context ctx, List<Option> options, Body r, double line) {
        Sim sim = ctx.sim;
        Body h = ctx.h;
        EngineBalanceConfig.Passing p = sim.config.passing();
        if (r.relX() < line - 1200) return;
        double space = 9400 - line;
        if (space < p.throughMinSpace()) return;
        double depth = Math.min(p.throughDepthMax(), space * p.throughDepthShare());
        double toRelX = line + depth;
        double toX = Pitch.rel(h.team, toRelX);
        double toY = r.y;
        double length = Pitch.meters(h.x, h.y, toX, toY);
        if (length > p.maxMeters()) return;
        double runnerTime = Pitch.meters(r.x, r.y, toX, toY) / r.topSpeed();
        double defenderTime = Double.MAX_VALUE;
        for (Body d : sim.team(h.team.opponent())) {
            defenderTime = Math.min(defenderTime, Pitch.meters(d.x, d.y, toX, toY) / d.topSpeed());
        }
        double margin = (defenderTime - runnerTime) * r.topSpeed();
        double openness = sim.laneOpenness(h, toX, toY);
        double success = Models.throughBall(p, h, r, length, ctx.pressure, openness, margin, sim.localEdge(r, toX, toY));
        double danger = sim.chanceQualityFor(r, toRelX, r.relY(), 0);
        double u = utility(ctx, h.relX(), toRelX, r.relY(), success, danger, length, true, (h.relX() + toRelX) / 2,
                ctx.escaping ? sim.pressureAt(h.team.opponent(), toX, toY, r) : 0, r);
        if (attacksTargetDefender(ctx, toX, toY)) u += sim.config.choice().targetDefender();
        options.add(new Option(Option.Kind.THROUGH_BALL, r, toX, toY, length, openness, 0, margin, danger, success, u));
    }

    private static void addCarry(Context ctx, List<Option> options, boolean advance) {
        Sim sim = ctx.sim;
        Body h = ctx.h;
        EngineBalanceConfig.Carrying c = sim.config.carrying();
        double toRelX = Pitch.clamp(h.relX() + (advance ? c.advanceUnits() : c.retainUnits()), 200, 9600);
        double toRelY = h.relY();
        if (advance && h.relX() > Pitch.SIZE / 2.0) {
            // In the attacking half a carry heads for goal, so wide carriers can improve their angle.
            double toGoalX = Pitch.SIZE - h.relX();
            double toGoalY = 5000 - h.relY();
            double len = StrictMath.hypot(toGoalX, toGoalY);
            toRelX = Pitch.clamp(h.relX() + c.advanceUnits() * toGoalX / len, 200, 9600);
            toRelY = h.relY() + c.advanceUnits() * toGoalY / len;
        }
        double toX = Pitch.rel(h.team, toRelX);
        double toY = Pitch.rel(h.team, toRelY);
        Body defender = Positioning.nearest(sim.team(h.team.opponent()), h.x, h.y);
        double defenderM = Pitch.meters(h.x, h.y, defender.x, defender.y);
        int defenderPace = defenderM < 10 ? (int) Math.round(defender.pace() * defender.fitness()) : 0;
        double success = Models.carry(c, h, ctx.pressure, defenderPace, advance, sim.localEdge(h, toX, toY));
        double danger = sim.chanceQualityFor(h, toRelX, toRelY, sim.shotPressureOn(h));
        double u = utility(ctx, h.relX(), toRelX, toRelY, success, danger, 0, false, h.relX(),
                ctx.escaping ? sim.pressureAt(h.team.opponent(), toX, toY, h) : ctx.pressure, h);
        options.add(new Option(advance ? Option.Kind.CARRY_ADVANCE : Option.Kind.CARRY_RETAIN, null, toX, toY,
                Pitch.meters(h.x, h.y, toX, toY), 1, 0, defenderM, danger, success, u));
    }

    /** A long ball out of pressure, aimed at the most advanced forward when one is in range (the outlet). */
    private static void addClearance(Context ctx, List<Option> options) {
        Body h = ctx.h;
        Sim sim = ctx.sim;
        // Aim at the forward with the best mix of depth and space: a marked striker is a poor outlet (D-067).
        Body outlet = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Body b : sim.team(h.team)) {
            if (b == h || b.keeper() || b.relX() < h.relX() + 2000) continue;
            if (Pitch.meters(h.x, h.y, b.x, b.y) > sim.config.outlets().outletMaxMeters()) continue;
            Body marker = Positioning.nearest(sim.team(h.team.opponent()), b.x, b.y);
            double space = Math.min(Pitch.meters(b.x, b.y, marker.x, marker.y), 10);
            double score = b.relX() + sim.config.outlets().spaceValuePerMeter() * space;
            if (score > bestScore) {
                bestScore = score;
                outlet = b;
            }
        }
        double toX;
        double toY;
        double success;
        if (outlet != null) {
            toX = outlet.x;
            toY = outlet.y;
            Body marker = Positioning.nearest(sim.team(h.team.opponent()), toX, toY);
            success = Models.sigmoid(Models.logit(sim.contestWinProbability(h.team, toX, toY))
                    + sim.config.outlets().duelSkill() * (outlet.ballControl() - marker.defending()) / 20.0);
        } else {
            toX = Pitch.rel(h.team, Math.min(h.relX() + 3500, 7000));
            toY = Pitch.rel(h.team, 5000 + (h.relY() - 5000) * 0.6);
            success = sim.contestWinProbability(h.team, toX, toY);
        }
        double u = utility(ctx, h.relX(), Pitch.rel(h.team, toX), Pitch.rel(h.team, toY), success, 0, 0, false,
                Pitch.rel(h.team, toX), ctx.pressure, outlet)
                + sim.config.choice().clearanceBias() + ctx.pressure;
        options.add(new Option(Option.Kind.CLEARANCE, outlet, toX, toY, Pitch.meters(h.x, h.y, toX, toY), 1, 0, 0, 0,
                success, u));
    }

    /** Kick it out: concede a throw-in, but stop the pressure and let the team reorganise. */
    private static void addClearToTouch(Context ctx, List<Option> options) {
        Body h = ctx.h;
        EngineBalanceConfig.Outlets o = ctx.sim.config.outlets();
        double toX = Pitch.rel(h.team, Math.min(h.relX() + 1500, 9000));
        double toY = Pitch.rel(h.team, h.relY() < 5000 ? 0 : Pitch.SIZE);
        double success = Models.sigmoid(o.touchBias() - o.touchPressure() * ctx.pressure);
        double u = ctx.sim.config.choice().clearanceBias() + ctx.pressure + o.touchUtility();
        options.add(new Option(Option.Kind.CLEAR_TO_TOUCH, null, toX, toY, Pitch.meters(h.x, h.y, toX, toY), 1, 0, 0, 0,
                success, u));
    }
}
