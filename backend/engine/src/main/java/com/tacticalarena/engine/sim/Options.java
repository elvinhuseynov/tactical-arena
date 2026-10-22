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
        boolean inRegainWindow = sim.secondsSinceRegain(team) <= cfg.choice().regainWindowSeconds();
        Context ctx = new Context(sim, h, tactics, orders.targetedOrder(), pressure, inRegainWindow);
        List<Option> options = new ArrayList<>();

        for (Body r : sim.team(team)) {
            if (r == h) continue;
            if (r.relX() > Pitch.SIZE / 2.0 && r.relX() > offsideLimit) continue;
            addPass(ctx, options, r);
            if (r.position().isRunner()) addThroughBall(ctx, options, r, line);
        }
        if (!h.keeper()) {
            addCarry(ctx, options, true);
            addCarry(ctx, options, false);
            double q = sim.chanceQualityFor(h, h.relX(), h.relY(), pressure);
            if (q > 0) {
                EngineBalanceConfig.Choice c = cfg.choice();
                options.add(new Option(Option.Kind.SHOT, null, Pitch.rel(team, Pitch.SIZE), Pitch.rel(team, 5000),
                        Models.distanceToGoalM(h.relX(), h.relY()), 1, 0, 0, q, q, c.shotBias() + c.shotWeight() * q));
            }
        }
        if (h.relX() < 3000 && (pressure > 0.6 || h.keeper())) addClearance(ctx, options);
        if (options.isEmpty()) addCarry(ctx, options, false);
        return options;
    }

    private record Context(Sim sim, Body h, TeamTactics tactics, TargetedOrder targeted, double pressure,
                           boolean inRegainWindow) {
    }

    private static double utility(Context ctx, double fromRelX, double toRelX, double toRelY, double success,
                                  double danger, double lengthM, boolean isPass) {
        EngineBalanceConfig.Choice c = ctx.sim.config.choice();
        double progress = c.progressPer10m() * ((toRelX - fromRelX) * Pitch.LENGTH_M / Pitch.SIZE) / 10;
        double safety = c.safety() * StrictMath.log(Math.max(success, 1e-6));
        if (ctx.inRegainWindow) {
            if (ctx.tactics.afterRegain() == TeamTactics.AfterRegain.COUNTER) progress *= 1 + c.counterProgressBoost();
            else safety *= 1 + c.secureSafetyBoost();
        }
        double u = progress + safety + c.danger() * danger;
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

    private static boolean attacksTargetDefender(Context ctx, double absX, double absY) {
        if (!(ctx.targeted instanceof TargetedOrder.TargetDefender td)) return false;
        Body nearest = Positioning.nearest(ctx.sim.team(ctx.h.team.opponent()), absX, absY);
        return nearest.id().equals(td.targetOpponentPlayerId());
    }

    private static void addPass(Context ctx, List<Option> options, Body r) {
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
        double success = Models.pass(p, h, r, length, ctx.pressure, openness, receiverPressure);
        double danger = sim.chanceQualityFor(r, r.relX(), r.relY(), receiverPressure);
        double u = utility(ctx, h.relX(), r.relX(), r.relY(), success, danger, length, true);
        if (attacksTargetDefender(ctx, r.x, r.y)) u += sim.config.choice().targetDefender();
        options.add(new Option(kind, r, r.x, r.y, length, openness, receiverPressure, 0, danger, success, u));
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
        double success = Models.throughBall(p, h, r, length, ctx.pressure, openness, margin);
        double danger = sim.chanceQualityFor(r, toRelX, r.relY(), 0);
        double u = utility(ctx, h.relX(), toRelX, r.relY(), success, danger, length, true);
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
        double success = Models.carry(c, h, ctx.pressure, defenderPace, advance);
        double danger = sim.chanceQualityFor(h, toRelX, toRelY, ctx.pressure);
        double u = utility(ctx, h.relX(), toRelX, toRelY, success, danger, 0, false);
        options.add(new Option(advance ? Option.Kind.CARRY_ADVANCE : Option.Kind.CARRY_RETAIN, null, toX, toY,
                Pitch.meters(h.x, h.y, toX, toY), 1, 0, defenderM, danger, success, u));
    }

    private static void addClearance(Context ctx, List<Option> options) {
        Body h = ctx.h;
        double toRelX = Math.min(h.relX() + 3500, 7000);
        double toRelY = 5000 + (h.relY() - 5000) * 0.6;
        double toX = Pitch.rel(h.team, toRelX);
        double toY = Pitch.rel(h.team, toRelY);
        double u = ctx.sim.config.choice().clearanceBias() + ctx.pressure;
        double success = ctx.sim.contestWinProbability(h.team, toX, toY);
        options.add(new Option(Option.Kind.CLEARANCE, null, toX, toY, Pitch.meters(h.x, h.y, toX, toY), 1, 0, 0, 0,
                success, u));
    }
}
