package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.Ball;
import com.tacticalarena.engine.model.PendingRestart;
import com.tacticalarena.engine.model.Band;
import com.tacticalarena.engine.model.Broadcast;
import com.tacticalarena.engine.model.Broadcast.Phase;
import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.Point;
import com.tacticalarena.engine.model.PrivateAudit;
import com.tacticalarena.engine.model.ReplayFrame;
import com.tacticalarena.engine.model.RoundSummary;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.pitch.FormationSlot;
import com.tacticalarena.engine.pitch.Formations;
import com.tacticalarena.engine.pitch.Pitch;
import com.tacticalarena.engine.rng.Rng;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Working state for one nine-minute round. Iteration order is always the fixed player list order and every
 * random draw comes from {@link Rng}, so identical inputs give identical outputs.
 */
final class Sim {
    private static final int NEVER = -100_000;

    final EngineBalanceConfig config;
    final PerTeam<ManagerOrders> orders;
    final List<Body> bodies = new ArrayList<>();
    private final Map<String, Body> byId = new HashMap<>();
    private final PerTeam<List<Body>> teams;
    private final Rng rng;
    private final long rngStart;
    private final MatchState start;
    private final int endSecond;

    int t;
    Body holder;
    TeamId possession;
    double ballX;
    double ballY;
    private final int[] lastRegain = {NEVER, NEVER};
    private final int[] score;

    private final List<MatchEvent> events = new ArrayList<>();
    private int sequence;
    private final List<PrivateAudit.DecisionTrace> decisions = new ArrayList<>();
    private final List<ReplayFrame> frames = new ArrayList<>();
    private final Stats stats = new Stats();
    private final BroadcastRecorder broadcast;

    private enum Restart { NONE, GOAL, GOAL_KICK, KEEPER_HOLD, OFFSIDE, THROW_IN, CORNER, FREE_KICK, PENALTY }

    /** Attacking team while a corner or crossed free kick is being set up (players walk into the box); else null. */
    TeamId setPieceSetup;
    /** Team kicking off while both sides walk back into kickoff shape after a goal; else null. */
    TeamId kickoffSetup;
    /** Restart taker walking to the spot where the ball waits (corner flag, touchline, penalty or centre spot). */
    Body restartTaker;
    double restartSpotX;
    double restartSpotY;
    /** During a penalty only the taker walks; everyone else holds position. */
    boolean onlyTakerMoves;
    /**
     * Restart exclusion (D-077): opponents of {@code exclusionTeam} keep {@code exclusionMeters} from the waiting ball,
     * or at a goal kick stay out of that team's penalty area, until the restart is played.
     */
    TeamId exclusionTeam;
    boolean exclusionPenaltyArea;
    double exclusionX;
    double exclusionY;
    double exclusionMeters;
    /** The defender carrying out each team's man-marking order this round (D-077), by team ordinal. */
    private final Body[] markers = new Body[2];
    private TeamId cornerTeam;
    /** Set when the round ends while a restart is being set up; carried into the next round (D-084). */
    private PendingRestart pendingRestart;
    private String setPieceKind;
    private boolean setPieceHeader;
    /** Made at the start of this round, before a ball is kicked (D-094); announced as the round's first events. */
    List<Changes.Made> substitutions = List.of();

    Sim(MatchState state, PerTeam<ManagerOrders> orders, EngineBalanceConfig config) {
        this.config = config;
        this.orders = orders;
        this.start = state;
        this.rng = new Rng(state.rngState());
        this.rngStart = state.rngState();
        this.t = state.simulatedSecond();
        this.endSecond = t + MatchState.ROUND_SECONDS;
        this.score = new int[]{state.score().blue(), state.score().red()};
        List<Body> blue = new ArrayList<>();
        List<Body> red = new ArrayList<>();
        for (PlayerState p : state.players()) {
            Body b = new Body(p, config);
            bodies.add(b);
            byId.put(p.id(), b);
            (p.teamId() == TeamId.BLUE ? blue : red).add(b);
        }
        this.teams = PerTeam.of(List.copyOf(blue), List.copyOf(red));
        this.ballX = state.ball().x();
        this.ballY = state.ball().y();
        this.holder = state.ball().holderId() == null ? null : byId.get(state.ball().holderId());
        this.possession = state.possessionTeamId();
        this.broadcast = new BroadcastRecorder(this);
    }

    List<Body> team(TeamId team) {
        return teams.get(team);
    }

    Body body(String id) {
        return byId.get(id);
    }

    // ---------------------------------------------------------------- spatial queries used by Options

    /** Sum of nearby opponents' closing pressure on a footballer; 0 = unpressed, ~1 = tightly pressed. */
    double pressureOn(Body b) {
        return pressureAt(b.team.opponent(), b.x, b.y, b);
    }

    /**
     * Pressure counting every nearby opponent in full, whichever way he faces. Chance quality uses this, as calibrated:
     * D-085 changes how the ball is moved, not how good a shot is.
     */
    double pressureAt(TeamId pressingTeam, double x, double y) {
        double radius = config.pressing().radiusMeters();
        double engaged = config.pressing().engagedMeters();
        double total = 0;
        for (Body o : team(pressingTeam)) {
            if (o.keeper()) continue;
            double d = Pitch.meters(o.x, o.y, x, y);
            total += Pitch.clamp((radius - d) / (radius - engaged), 0, 1) * (0.5 + o.defending() / 200.0) * o.fitness();
        }
        return total;
    }

    /** Shot pressure on a footballer: {@link #pressureAt(TeamId, double, double)} at his spot. */
    double shotPressureOn(Body b) {
        return pressureAt(b.team.opponent(), b.x, b.y);
    }

    /**
     * Pressure on passing, receiving and carrying (D-085): a defender the play has gone past counts less.
     *
     * @param attacker the player on the ball (or arriving) at the spot, whom a beaten defender has to chase; null for none
     */
    double pressureAt(TeamId pressingTeam, double x, double y, Body attacker) {
        double radius = config.pressing().radiusMeters();
        double engaged = config.pressing().engagedMeters();
        double total = 0;
        for (Body o : team(pressingTeam)) {
            if (o.keeper()) continue;
            double d = Pitch.meters(o.x, o.y, x, y);
            double closeness = Pitch.clamp((radius - d) / (radius - engaged), 0, 1);
            if (closeness > 0) total += closeness * (0.5 + o.defending() / 200.0) * o.fitness() * facing(o, x, attacker);
        }
        return total;
    }

    /**
     * D-085: how much of a defender still counts at a spot. 1 when he is goal-side of it; when the play has gone past
     * him, {@code chaseWeight} scaled by his pace against the attacker's; linear in between.
     */
    double facing(Body defender, double x, Body attacker) {
        EngineBalanceConfig.Transitions tr = config.transitions();
        if (tr.chaseWeight() >= 1) return 1;
        TeamId attacking = defender.team.opponent();
        double goalSideM = (Pitch.rel(attacking, defender.x) - Pitch.rel(attacking, x)) * Pitch.LENGTH_M / Pitch.SIZE;
        double goalSide = Pitch.clamp(0.5 + goalSideM / (2 * tr.sideMeters()), 0, 1);
        double chase = tr.chaseWeight();
        if (attacker != null) {
            chase *= Pitch.clamp(defender.pace() * defender.fitness() / Math.max(1.0, attacker.pace() * attacker.fitness()),
                    tr.chasePaceMin(), tr.chasePaceMax());
        }
        chase = Math.min(1, chase);
        return chase + (1 - chase) * goalSide;
    }

    /** D-085: success-logit shift for an action ending at (x, y) with {@code onBall} on the ball there; 0 when even. */
    double localEdge(Body onBall, double x, double y) {
        double perPlayer = config.transitions().perPlayer();
        return perPlayer == 0 ? 0 : perPlayer * localBalance(onBall, x, y);
    }

    /**
     * D-085: attackers minus defenders within {@code localRadiusMeters} of (x, y), capped at ±cap. Attackers are
     * {@code onBall} plus teammates he has an open lane to, weighted by ability and fitness; defenders are weighted by
     * ability, fitness and how goal-side they are ({@link #facing}).
     */
    double localBalance(Body onBall, double x, double y) {
        EngineBalanceConfig.Transitions tr = config.transitions();
        double radius = tr.localRadiusMeters();
        double attackers = (0.5 + onBall.ballControl() / 200.0) * onBall.fitness();
        for (Body a : team(onBall.team)) {
            if (a == onBall || a.keeper()) continue;
            if (Pitch.meters(a.x, a.y, x, y) > radius) continue;
            if (laneOpenness(onBall.team, x, y, a.x, a.y) < tr.supportLaneOpen()) continue;
            attackers += (0.5 + a.ballControl() / 200.0) * a.fitness();
        }
        double defenders = 0;
        for (Body d : team(onBall.team.opponent())) {
            if (d.keeper() || Pitch.meters(d.x, d.y, x, y) > radius) continue;
            defenders += (0.5 + d.defending() / 200.0) * d.fitness() * facing(d, x, onBall);
        }
        return Pitch.clamp(attackers - defenders, -tr.cap(), tr.cap());
    }

    /** Outfielders of {@code team} between {@code relX} (in that team's frame) and their own goal, not counting {@code except}. */
    int goalSideCount(TeamId team, double relX, Body except) {
        int n = 0;
        for (Body b : team(team)) {
            if (b != except && !b.keeper() && b.relX() < relX) n++;
        }
        return n;
    }

    /** D-088: {@code team} has fewer than {@code settledCover} outfielders goal-side of the ball. */
    boolean unsettled(TeamId team) {
        return goalSideCount(team, Pitch.rel(team, ballX), null) < config.regainOrders().settledCover();
    }

    /**
     * Whether {@code team} is in its after-regain mode. The window is {@code regainWindowSeconds}; with D-088 COUNTER's
     * fast-attack mode also ends as soon as the opponent has settled.
     */
    boolean inRegainMode(TeamId team) {
        if (secondsSinceRegain(team) > config.choice().regainWindowSeconds()) return false;
        if (config.regainOrders().conditional() == 0) return true;
        return orders.get(team).tactics().afterRegain() != TeamTactics.AfterRegain.COUNTER || unsettled(team.opponent());
    }

    void markRegain(TeamId team) {
        lastRegain[team.ordinal()] = t;
    }

    /**
     * Pressure on {@code b} from opponents no deeper than him (toward their own goal): on a cut-back the defence has
     * been dragged back facing its goal, so only those level or in front can close him down (D-082).
     */
    double pressureFromFront(Body b) {
        double radius = config.pressing().radiusMeters();
        double engaged = config.pressing().engagedMeters();
        double total = 0;
        for (Body o : team(b.team.opponent())) {
            if (o.keeper() || Pitch.rel(b.team, o.x) > b.relX() + 100) continue;
            double d = Pitch.meters(o.x, o.y, b.x, b.y);
            total += Pitch.clamp((radius - d) / (radius - engaged), 0, 1) * (0.5 + o.defending() / 200.0) * o.fitness();
        }
        return total;
    }

    double laneOpenness(Body passer, double toX, double toY) {
        return laneOpenness(passer.team, passer.x, passer.y, toX, toY);
    }

    double laneOpenness(TeamId passing, double fromX, double fromY, double toX, double toY) {
        double closest = Double.MAX_VALUE;
        for (Body o : team(passing.opponent())) {
            closest = Math.min(closest, Pitch.metersToSegment(o.x, o.y, fromX, fromY, toX, toY));
        }
        return Pitch.clamp(closest / config.passing().laneOpenMeters(), 0, 1);
    }

    double chanceQualityFor(Body shooter, double relX, double relY, double pressure) {
        Body keeper = keeper(shooter.team.opponent());
        return Models.chanceQuality(config.shooting(), relX, relY, pressure, shotBlockers(shooter.team, relX, relY),
                shooter.finishing(), shooter.fitness(), keeper.gk().shotStopping());
    }

    /** Opposing outfielders standing in the lane between a shooting position and the goal centre. */
    int shotBlockers(TeamId shooting, double relX, double relY) {
        double x = Pitch.rel(shooting, relX);
        double y = Pitch.rel(shooting, relY);
        double goalX = Pitch.rel(shooting, Pitch.SIZE);
        double goalY = Pitch.rel(shooting, 5000);
        int count = 0;
        for (Body d : team(shooting.opponent())) {
            if (!d.keeper() && Pitch.metersToSegment(d.x, d.y, x, y, goalX, goalY) <= config.shooting().blockRadiusMeters()) count++;
        }
        return count;
    }

    int secondsSinceRegain(TeamId team) {
        return t - lastRegain[team.ordinal()];
    }

    /** Probability that {@code team} reaches a loose ball at (x, y) first, from each side's fastest arrival. */
    double contestWinProbability(TeamId team, double x, double y) {
        double own = arrivalSeconds(fastestTo(team, x, y), x, y);
        double opp = arrivalSeconds(fastestTo(team.opponent(), x, y), x, y);
        return Models.sigmoid(config.passing().contestPerSecond() * (opp - own));
    }

    private Body fastestTo(TeamId team, double x, double y) {
        return fastestTo(team, x, y, List.of());
    }

    private Body fastestTo(TeamId team, double x, double y, List<Body> except) {
        Body best = null;
        double bestTime = Double.MAX_VALUE;
        for (Body b : team(team)) {
            if (except.contains(b)) continue;
            double time = arrivalSeconds(b, x, y);
            if (time < bestTime) {
                bestTime = time;
                best = b;
            }
        }
        return best;
    }

    private static double arrivalSeconds(Body b, double x, double y) {
        return Pitch.meters(b.x, b.y, x, y) / b.topSpeed();
    }

    private Body keeper(TeamId team) {
        return team(team).stream().filter(Body::keeper).findFirst().orElseThrow();
    }

    // ---------------------------------------------------------------- main loop

    void run() {
        for (Changes.Made m : substitutions) substitutionEvent(m);
        if (t == 0) kickoff(start.firstHalfKickoff());
        else if (t == MatchState.HALF_TIME_SECONDS) kickoff(start.firstHalfKickoff().opponent());
        else if (holder == null) kickoff(t < MatchState.HALF_TIME_SECONDS ? start.firstHalfKickoff()
                : start.firstHalfKickoff().opponent());
        boolean resume = start.pendingRestart() != null && t != 0 && t != MatchState.HALF_TIME_SECONDS;
        frame(events.isEmpty() ? "r" + start.roundIndex() + "-start" : lastEventId());
        broadcast.start();
        // The set-up walk is watched like any other, so it resumes after the track has started (D-084).
        if (resume) {
            resumeRestart(start.pendingRestart());
            frame(lastEventId());
        }
        while (t < endSecond) step();
        broadcast.finish();
    }

    private void step() {
        broadcast.phase(Phase.PLAY, null);
        exclusionTeam = null;
        Body h = holder;
        TeamId stepTeam = possession;
        double stepBallX = ballX;
        List<Option> options = Options.generate(this, h);
        double[] probabilities = softmax(options);
        int chosen = sample(probabilities, rng.next());
        Option o = options.get(chosen);
        double roll = rng.next();
        int firstEvent = events.size();

        Restart restart = resolve(h, o, roll);
        Positioning.standOffCarrier(this);
        if (restart == Restart.NONE && possession == stepTeam) Positioning.markBypassed(this);
        recordDecision(events.get(firstEvent).id(), h, options, probabilities, chosen, o.success(), roll);
        advance(duration(o.kind()), stepTeam, stepBallX);
        applyRestart(restart);
        frame(lastEventId());
    }

    private double[] softmax(List<Option> options) {
        double temperature = config.choice().temperature();
        double max = Double.NEGATIVE_INFINITY;
        for (Option o : options) max = Math.max(max, o.utility());
        double[] p = new double[options.size()];
        double sum = 0;
        for (int i = 0; i < p.length; i++) {
            p[i] = StrictMath.exp((options.get(i).utility() - max) / temperature);
            sum += p[i];
        }
        for (int i = 0; i < p.length; i++) p[i] /= sum;
        return p;
    }

    private static int sample(double[] probabilities, double u) {
        double cumulative = 0;
        for (int i = 0; i < probabilities.length; i++) {
            cumulative += probabilities[i];
            if (u < cumulative) return i;
        }
        return probabilities.length - 1;
    }

    private int duration(Option.Kind kind) {
        EngineBalanceConfig.Timing tm = config.timing();
        return switch (kind) {
            case PASS_SHORT -> tm.shortPass();
            case PASS_PROGRESSIVE -> tm.progressivePass();
            case PASS_LONG -> tm.longPass();
            case PASS_SWITCH -> tm.switchPass();
            case THROUGH_BALL -> tm.throughBall();
            case CLEARANCE, CLEAR_TO_TOUCH -> tm.clearance();
            case CROSS -> tm.longPass();
            case CUT_BACK -> tm.shortPass();
            case CARRY_ADVANCE -> tm.carryAdvance();
            case CARRY_RETAIN -> tm.carryRetain();
            case SHOT -> tm.shot();
        };
    }

    /** Moves time forward with players repositioning; clamped so the round ends at exactly 540 s. */
    private void advance(int seconds, TeamId stepTeam, double stepBallX) {
        int dt = Math.min(seconds, endSecond - t);
        if (dt <= 0) return;
        stats.possession[stepTeam.ordinal()] += dt;
        for (TeamId team : TeamId.values()) {
            if (Pitch.rel(team, stepBallX) > Pitch.SIZE / 2.0) stats.opponentHalf[team.ordinal()] += dt;
        }
        moveFor(dt, possession != stepTeam ? stepTeam : null);
    }

    /** Ball out of play while players walk into restart positions; no possession time is credited. */
    private void walk(int seconds) {
        int dt = Math.min(seconds, endSecond - t);
        if (dt > 0) moveFor(dt, null);
    }

    private void moveFor(int dt, TeamId justLostBall) {
        broadcast.begin();
        Positioning.assignTargets(this);
        Positioning.move(this, dt, justLostBall);
        broadcast.end(dt, true);
        t += dt;
        for (Body b : bodies) {
            if (!b.tiringReported && b.energy < config.stamina().tiringThreshold()) {
                b.tiringReported = true;
                SortedMap<String, Object> e = new TreeMap<>();
                e.put("energy", (int) Math.round(b.energy));
                emit(EventType.FATIGUE, b.team, b, null, point(b.x, b.y), null, null, e);
            }
        }
    }

    /** Ball out of play: the clock runs, nobody repositions, everyone recovers nothing but still burns a little. */
    private void pause(int seconds) {
        int dt = Math.min(seconds, endSecond - t);
        if (dt <= 0) return;
        broadcast.begin();
        for (Body b : bodies) Stamina.drain(config.stamina(), b, dt, 0);
        broadcast.end(dt, false);
        t += dt;
    }

    // ---------------------------------------------------------------- resolution

    private Restart resolve(Body h, Option o, double roll) {
        return switch (o.kind()) {
            case SHOT -> shoot(h, o, roll);
            case CARRY_ADVANCE, CARRY_RETAIN -> carry(h, o, roll);
            case CLEARANCE -> clearance(h, o, roll);
            case CLEAR_TO_TOUCH -> clearToTouch(h, o, roll);
            case CROSS -> cross(h, o, roll);
            default -> pass(h, o, roll);
        };
    }

    private SortedMap<String, Object> passEvidence(Body h, Option o) {
        SortedMap<String, Object> e = new TreeMap<>();
        e.put("passType", o.kind().passType());
        e.put("lengthMeters", r1(o.lengthM()));
        e.put("forwardMeters", r1((Pitch.rel(h.team, o.toX()) - h.relX()) * Pitch.LENGTH_M / Pitch.SIZE));
        e.put("passerPressure", r3(pressureOn(h)));
        e.put("laneOpenness", r3(o.laneOpenness()));
        e.put("zone", Pitch.zoneOf(h.team, h.x, h.y).id());
        return e;
    }

    private Restart pass(Body h, Option o, double roll) {
        Body r = o.receiver();
        int team = h.team.ordinal();
        stats.passesAttempted[team]++;
        SortedMap<String, Object> e = passEvidence(h, o);
        e.put("receiverPressure", r3(o.receiverPressure()));
        if (o.kind() == Option.Kind.THROUGH_BALL) {
            double line = Positioning.offsideLine(this, h.team.opponent());
            e.put("depthBehindLineMeters", r1((Pitch.rel(h.team, o.toX()) - line) * Pitch.LENGTH_M / Pitch.SIZE));
            e.put("raceMarginMeters", r1(o.nearestDefenderM()));
            double timedX = r.relX() + rng.symmetric(config.offside().runTimingJitterUnits());
            double limit = Math.max(line, h.relX()) + config.offside().toleranceUnits();
            if (timedX > Math.max(limit, Pitch.SIZE / 2.0)) {
                e.put("completed", false);
                e.put("offside", true);
                emit(EventType.PASS, h.team, h, r, point(h.x, h.y), point(o.toX(), o.toY()), null, e);
                Body taker = Positioning.nearest(team(h.team.opponent()), r.x, r.y);
                giveBall(taker, taker.x, taker.y);
                return Restart.OFFSIDE;
            }
        }
        boolean contested = o.aerialWin() < 1;
        if (contested) e.put("aerialDuel", true);
        if (roll < o.success()) {
            e.put("completed", true);
            emit(EventType.PASS, h.team, h, r, point(h.x, h.y), point(o.toX(), o.toY()), null, e);
            stats.passesCompleted[team]++;
            if (o.kind() == Option.Kind.THROUGH_BALL) collect(r, o.toX(), o.toY());
            else giveBall(r, r.x, r.y);
            // A cut-back is met first time: no carry step for the retreating defence to close him down (D-082).
            if (o.kind() == Option.Kind.CUT_BACK) return shoot(r, shotFrom(r, chanceQualityFor(r, r.relX(), r.relY(), pressureFromFront(r))), rng.next());
            return Restart.NONE;
        }
        e.put("completed", false);
        // A failed contested pass was either inaccurate or arrived and lost the header; split by their probabilities.
        double accuracy = o.success() / o.aerialWin();
        boolean lostHeader = contested && rng.next() < accuracy * (1 - o.aerialWin()) / (1 - o.success());
        if (contested) e.put("headerWon", false);
        String passId = emit(EventType.PASS, h.team, h, r, point(h.x, h.y), point(o.toX(), o.toY()), null, e);
        if (lostHeader) {
            looseBall(h.team.opponent(), r.x, r.y, passId);
            return Restart.NONE;
        }
        Body interceptor = null;
        double closest = Double.MAX_VALUE;
        for (Body d : team(h.team.opponent())) {
            double dist = Pitch.metersToSegment(d.x, d.y, h.x, h.y, o.toX(), o.toY());
            if (dist < closest) {
                closest = dist;
                interceptor = d;
            }
        }
        if (interceptor != null && closest <= config.passing().interceptReachMeters()) {
            double f = Pitch.projection(interceptor.x, interceptor.y, h.x, h.y, o.toX(), o.toY());
            changePossession(EventType.INTERCEPTION, interceptor, h.x + f * (o.toX() - h.x),
                    h.y + f * (o.toY() - h.y), passId);
        } else {
            looseBall(h.team, o.toX(), o.toY(), passId);
        }
        return Restart.NONE;
    }

    /**
     * Open-play cross (D-082): inaccurate deliveries go to the defence. An accurate one is attacked by the target and
     * the defender who gets there first (both run for collectSeconds, as at set pieces); the aerial duel is already
     * folded into {@code o.success()} via {@code o.aerialWin()}. A won duel is a header from where he meets it, a lost
     * one a second ball at the edge of the box.
     */
    private Restart cross(Body h, Option o, double roll) {
        Body r = o.receiver();
        int team = h.team.ordinal();
        stats.passesAttempted[team]++;
        SortedMap<String, Object> e = passEvidence(h, o);
        e.put("receiverPressure", r3(o.receiverPressure()));
        e.put("aerialDuel", true);
        double accuracy = o.success() / o.aerialWin();
        e.put("accuracy", r3(accuracy));
        e.put("headerWinProbability", r3(o.aerialWin()));
        boolean accurate = roll < accuracy;
        Body d = closestDefender(h.team.opponent(), o.toX(), o.toY());
        if (accurate) {
            approach(r, o.toX(), o.toY());
            approach(d, o.toX(), o.toY());
        }
        if (roll < o.success()) {
            e.put("completed", true);
            e.put("headerWon", true);
            emit(EventType.PASS, h.team, h, r, point(h.x, h.y), point(r.x, r.y), null, e);
            stats.passesCompleted[team]++;
            giveBall(r, r.x, r.y);
            setPieceHeader = true;
            Restart next = shoot(r, shotFrom(r, headerQualityAt(r, r.x, r.y)), rng.next());
            setPieceHeader = false;
            return next;
        }
        e.put("completed", false);
        if (accurate) e.put("headerWon", false);
        String passId = emit(EventType.PASS, h.team, h, r, point(h.x, h.y), point(o.toX(), o.toY()), null, e);
        if (accurate) {
            looseBall(h.team.opponent(), Pitch.rel(h.team, 7600), o.toY(), passId, List.of(r, d));
        } else {
            Body winner = Positioning.nearest(team(h.team.opponent()), o.toX(), o.toY());
            changePossession(EventType.INTERCEPTION, winner, winner.x, winner.y, passId);
        }
        return Restart.NONE;
    }

    /** A shot by {@code shooter} from where he stands with chance quality {@code q}. */
    private Option shotFrom(Body shooter, double q) {
        return new Option(Option.Kind.SHOT, null, Pitch.rel(shooter.team, Pitch.SIZE), Pitch.rel(shooter.team, 5000),
                Models.distanceToGoalM(shooter.relX(), shooter.relY()), 1, 0, 0, q, q, 0);
    }

    /** Delivery accuracy of a cross of {@code lengthM} metres by {@code passer} under {@code pressure} (D-082). */
    double crossAccuracy(Body passer, double lengthM, double pressure) {
        EngineBalanceConfig.Crossing c = config.crossing();
        return Models.sigmoid(c.accuracyBias() + c.skill() * Models.skill(passer.passing(), passer.fitness())
                - c.pressure() * pressure - c.lengthPer10m() * lengthM / 10);
    }

    /**
     * The teammate of {@code passer} (not the passer, not the keeper, onside at {@code offsideLimit}) who would arrive
     * at (x, y) first; null if nobody can get there within twice collectSeconds of running.
     */
    Body firstTo(TeamId team, double x, double y, Body passer, double offsideLimit) {
        Body best = null;
        double bestSeconds = 2 * config.movement().collectSeconds();
        for (Body b : team(team)) {
            if (b == passer || b.keeper() || b.relX() > offsideLimit) continue;
            double seconds = Pitch.meters(b.x, b.y, x, y) / b.topSpeed();
            if (seconds < bestSeconds) {
                bestSeconds = seconds;
                best = b;
            }
        }
        return best;
    }

    /** Metres {@code b} is still short of (x, y) after collectSeconds of running toward it. */
    private double lateMeters(Body b, double x, double y) {
        return Math.max(0, Pitch.meters(b.x, b.y, x, y) - b.topSpeed() * config.movement().collectSeconds());
    }

    /**
     * Probability that {@code target} wins a cross at (x, y) in the air against the outfield defender who would get
     * there first: heading gap plus who arrives later, as at set pieces (D-059, D-081, D-082).
     */
    double crossDuel(Body target, double x, double y) {
        EngineBalanceConfig.SetPieces sp = config.setPieces();
        Body d = closestDefender(target.team.opponent(), x, y);
        double gap = lateMeters(target, x, y) - lateMeters(d, x, y);
        return Models.sigmoid(config.crossing().duelBias() + sp.duelSkill()
                * (target.heading() * target.fitness() - d.heading() * d.fitness()) / 20.0 - sp.arrivalGapPerMeter() * gap);
    }

    private Body closestDefender(TeamId team, double x, double y) {
        return Positioning.nearest(team(team).stream().filter(b -> !b.keeper()).toList(), x, y);
    }

    /**
     * Chance quality of a header by {@code b} from (x, y) (D-081, D-082). A header is met under an aerial challenge, so
     * pressure and blockers are at least the set-piece box assumptions.
     */
    double headerQualityAt(Body b, double x, double y) {
        EngineBalanceConfig.SetPieces sp = config.setPieces();
        Body keeper = keeper(b.team.opponent());
        double rx = Pitch.rel(b.team, x);
        double ry = Pitch.rel(b.team, y);
        double open = Models.chanceQuality(config.shooting(), rx, ry,
                Math.max(sp.boxPressure(), pressureAt(b.team.opponent(), x, y)),
                Math.max(sp.boxBlockers(), shotBlockers(b.team, rx, ry)), b.heading(), b.fitness(), keeper.gk().shotStopping());
        return open <= 0 ? 0 : Models.sigmoid(Models.logit(open) - config.setPieces().headerPenalty());
    }

    private Restart clearance(Body h, Option o, double roll) {
        stats.passesAttempted[h.team.ordinal()]++;
        SortedMap<String, Object> e = passEvidence(h, o);
        boolean won = roll < o.success();
        e.put("completed", won);
        e.put("outlet", o.receiver() != null);
        String passId = emit(EventType.PASS, h.team, h, o.receiver(), point(h.x, h.y), point(o.toX(), o.toY()), null, e);
        if (won) {
            stats.passesCompleted[h.team.ordinal()]++;
            Body r = o.receiver() != null ? o.receiver() : fastestTo(h.team, o.toX(), o.toY());
            collect(r, o.toX(), o.toY());
        } else {
            changePossession(EventType.TURNOVER, fastestTo(h.team.opponent(), o.toX(), o.toY()), o.toX(), o.toY(), passId);
        }
        return Restart.NONE;
    }

    private Restart clearToTouch(Body h, Option o, double roll) {
        SortedMap<String, Object> e = passEvidence(h, o);
        boolean out = roll < o.success();
        e.put("completed", out);
        e.put("outOfPlay", out);
        String passId = emit(EventType.PASS, h.team, h, null, point(h.x, h.y), point(o.toX(), o.toY()), null, e);
        if (!out) {
            // Blocked: the ball stays loose where it was struck.
            looseBall(h.team, h.x, h.y, passId);
            return Restart.NONE;
        }
        Body taker = Positioning.nearest(team(h.team.opponent()).stream().filter(b -> !b.keeper()).toList(), o.toX(), o.toY());
        placeRestartBall(taker, o.toX(), Pitch.clamp(o.toY(), 50, Pitch.SIZE - 50));
        return Restart.THROW_IN;
    }

    private Restart carry(Body h, Option o, double roll) {
        boolean advance = o.kind() == Option.Kind.CARRY_ADVANCE;
        SortedMap<String, Object> e = new TreeMap<>();
        e.put("carryType", advance ? "ADVANCE" : "RETAIN");
        e.put("pressure", r3(pressureOn(h)));
        e.put("nearestDefenderMeters", r1(o.nearestDefenderM()));
        e.put("zone", Pitch.zoneOf(h.team, h.x, h.y).id());
        if (roll < o.success()) {
            double reach = h.topSpeed() * 0.8 * duration(o.kind());
            double distance = Pitch.meters(h.x, h.y, o.toX(), o.toY());
            double f = distance <= reach || distance == 0 ? 1 : reach / distance;
            double fromX = h.x;
            double fromY = h.y;
            h.x += (o.toX() - h.x) * f;
            h.y += (o.toY() - h.y) * f;
            Stamina.drain(config.stamina(), h, 0, Math.min(distance, reach));
            e.put("completed", true);
            e.put("meters", r1(Math.min(distance, reach)));
            emit(EventType.DRIBBLE, h.team, h, null, point(fromX, fromY), point(h.x, h.y), null, e);
            giveBall(h, h.x, h.y);
            return Restart.NONE;
        }
        e.put("completed", false);
        e.put("meters", 0.0);
        Body tackler = Positioning.nearest(team(h.team.opponent()), h.x, h.y);
        boolean challenged = Pitch.meters(tackler.x, tackler.y, h.x, h.y) <= 6;
        double foulChance = config.setPieces().foulShare() * (inPenaltyArea(h) ? config.setPieces().boxFoulFactor() : 1);
        if (challenged && rng.next() < foulChance) {
            e.put("foul", true);
            emit(EventType.DRIBBLE, h.team, h, tackler, point(h.x, h.y), point(h.x, h.y), null, e);
            stats.fouls[tackler.team.ordinal()]++;
            giveBall(h, h.x, h.y);
            return inPenaltyArea(h) ? Restart.PENALTY : Restart.FREE_KICK;
        }
        String carryId = emit(EventType.DRIBBLE, h.team, h, null, point(h.x, h.y), point(h.x, h.y), null, e);
        if (challenged) {
            changePossession(EventType.TURNOVER, tackler, h.x, h.y, carryId);
        } else {
            looseBall(h.team, h.x, h.y, carryId);
        }
        return Restart.NONE;
    }

    private Restart shoot(Body h, Option o, double roll) {
        EngineBalanceConfig.Shooting s = config.shooting();
        TeamId attack = h.team;
        Body keeper = keeper(attack.opponent());
        int team = attack.ordinal();
        stats.shots[team]++;
        stats.chanceQuality[team] += o.chanceQuality();
        SortedMap<String, Object> e = new TreeMap<>();
        e.put("distanceMeters", r1(o.lengthM()));
        e.put("lateralMeters", r1(Math.abs(h.relY() - 5000) * Pitch.WIDTH_M / Pitch.SIZE));
        e.put("pressure", r3(shotPressureOn(h)));
        e.put("chanceQuality", r3(o.chanceQuality()));
        int blockers = shotBlockers(attack, h.relX(), h.relY());
        e.put("blockers", blockers);
        if (setPieceKind != null) e.put("setPiece", setPieceKind);
        if (setPieceHeader) e.put("header", true);
        e.put("secondsSinceRegain", Math.min(secondsSinceRegain(attack), 999));
        e.put("zone", Pitch.zoneOf(attack, h.x, h.y).id());
        Point from = point(h.x, h.y);
        Point goal = point(Pitch.rel(attack, Pitch.SIZE), Pitch.rel(attack, 5000));

        if (roll < o.chanceQuality()) {
            e.put("outcome", "GOAL");
            String shotId = emit(EventType.SHOT, attack, h, keeper, from, goal, null, e);
            stats.onTarget[team]++;
            stats.goals[team]++;
            score[team]++;
            SortedMap<String, Object> g = new TreeMap<>();
            g.put("scoreBlue", score[0]);
            g.put("scoreRed", score[1]);
            emit(EventType.GOAL, attack, h, keeper, from, goal, shotId, g);
            return Restart.GOAL;
        }
        boolean onTarget = rng.next() < s.onTargetShare();
        if (!onTarget) {
            e.put("outcome", "MISSED");
            boolean deflected = blockers > 0 && rng.next() < config.setPieces().cornerFromBlockedMiss();
            if (deflected) e.put("deflected", true);
            emit(EventType.SHOT, attack, h, keeper, from, goal, null, e);
            if (deflected) {
                cornerTeam = attack;
                return Restart.CORNER;
            }
            return Restart.GOAL_KICK;
        }
        e.put("outcome", "SAVED");
        String shotId = emit(EventType.SHOT, attack, h, keeper, from, goal, null, e);
        stats.onTarget[team]++;
        boolean held = rng.next() < Models.keeperHolds(s, keeper.gk().handling());
        boolean parriedOut = !held && rng.next() < config.setPieces().cornerFromParry();
        SortedMap<String, Object> sv = new TreeMap<>();
        sv.put("held", held);
        if (!held) sv.put("parriedOut", parriedOut);
        emit(EventType.SAVE, attack.opponent(), keeper, h, point(keeper.x, keeper.y), point(keeper.x, keeper.y), shotId, sv);
        if (held) {
            markRegain(attack.opponent());
            giveBall(keeper, keeper.x, keeper.y);
            return Restart.KEEPER_HOLD;
        }
        if (parriedOut) {
            cornerTeam = attack;
            return Restart.CORNER;
        }
        double reboundX = Pitch.rel(attack, 9200);
        double reboundY = Pitch.rel(attack, 2500 + h.relY() * 0.5);
        looseBall(attack, reboundX, reboundY, shotId);
        return Restart.NONE;
    }

    /** Ball is free at (x, y): the side that arrives first (softened by chance) collects it. */
    private void looseBall(TeamId lastTouch, double x, double y, String causeId) {
        looseBall(lastTouch, x, y, causeId, List.of());
    }

    /** As above, but {@code duellists} (who have just gone up for a header) cannot also run onto the second ball. */
    private void looseBall(TeamId lastTouch, double x, double y, String causeId, List<Body> duellists) {
        boolean kept = rng.next() < contestWinProbability(lastTouch, x, y);
        if (kept) {
            collect(fastestTo(lastTouch, x, y, duellists), x, y);
        } else {
            changePossession(EventType.TURNOVER, fastestTo(lastTouch.opponent(), x, y, duellists), x, y, causeId);
        }
    }

    private void changePossession(EventType type, Body winner, double x, double y, String causeId) {
        TeamId loser = winner.team.opponent();
        SortedMap<String, Object> e = new TreeMap<>();
        Band lostBand = Pitch.bandOf(Pitch.rel(loser, x));
        e.put("lostBand", lostBand.name());
        e.put("regainBand", Pitch.bandOf(Pitch.rel(winner.team, x)).name());
        Point from = point(winner.x, winner.y);
        collect(winner, x, y);
        emit(type, winner.team, winner, null, from, point(winner.x, winner.y), causeId, e);
        stats.lostByBand[loser.ordinal()] = stats.lostByBand[loser.ordinal()].plus(lostBand);
        markRegain(winner.team);
    }

    /**
     * {@code b} moves toward the ball by at most {@code collectSeconds} of top speed; if that is not enough the ball
     * travels the rest of the way to meet him. Players never jump (D-064).
     */
    private void collect(Body b, double x, double y) {
        double distance = Pitch.meters(b.x, b.y, x, y);
        double reach = b.topSpeed() * config.movement().collectSeconds();
        double f = distance <= reach || distance == 0 ? 1 : reach / distance;
        b.x += (x - b.x) * f;
        b.y += (y - b.y) * f;
        Stamina.drain(config.stamina(), b, 0, Math.min(distance, reach));
        giveBall(b, b.x, b.y);
    }

    /** The ball waits at (x, y) for {@code taker}, who walks there before the restart is taken. */
    /**
     * True (and the restart is carried into the next round) when the round ended before this restart's set-up was
     * done, so it is not taken wherever the taker stands (D-084).
     */
    private boolean cutShort(Restart restart, Body taker, double spotX, double spotY) {
        if (t < endSecond) return false;
        pendingRestart = new PendingRestart(restart.name(), taker.id(), round(spotX), round(spotY));
        // The ball stays on its spot; the taker is still walking to it.
        ballX = spotX;
        ballY = spotY;
        return true;
    }

    /** Start of a round that inherited a restart still being set up: the same taker resumes it at the same spot. */
    private void resumeRestart(PendingRestart p) {
        Body taker = byId.get(p.takerId());
        Restart restart = Restart.valueOf(p.restart());
        if (restart == Restart.FREE_KICK) {
            giveBall(taker, p.spotX(), p.spotY());
        } else {
            placeRestartBall(taker, p.spotX(), p.spotY());
        }
        if (restart == Restart.CORNER) cornerTeam = taker.team;
        applyRestart(restart);
    }

    private void placeRestartBall(Body taker, double x, double y) {
        holder = taker;
        possession = taker.team;
        ballX = Pitch.clamp(x, 0, Pitch.SIZE);
        ballY = Pitch.clamp(y, 0, Pitch.SIZE);
        restartTaker = taker;
        restartSpotX = ballX;
        restartSpotY = ballY;
    }

    /** The referee waits, two seconds at a time and at most {@code Restarts.maxWaitSeconds}, until nobody encroaches. */
    private void waitForDistance() {
        int waited = 0;
        while (t < endSecond && waited < config.restarts().maxWaitSeconds() && encroached()) {
            walk(2);
            waited += 2;
        }
    }

    private boolean encroached() {
        if (exclusionTeam == null || exclusionPenaltyArea) return false;
        for (Body b : team(exclusionTeam.opponent())) {
            if (Pitch.meters(b.x, b.y, exclusionX, exclusionY) < exclusionMeters - 0.25) return true;
        }
        return false;
    }

    /** Opponents of {@code team} keep {@code meters} from the ball where it now waits (D-077). */
    private void exclude(TeamId team, double meters) {
        exclusionTeam = team;
        exclusionPenaltyArea = false;
        exclusionX = ballX;
        exclusionY = ballY;
        exclusionMeters = meters;
    }

    /**
     * The defender who carries out {@code team}'s man-marking order on {@code target} this round: the outfielder
     * whose formation slot sits nearest the target's (so a centre-back takes a striker), fixed for the round (D-077).
     */
    Body markerFor(TeamId team, Body target) {
        Body cached = markers[team.ordinal()];
        if (cached != null) return cached;
        FormationSlot targetSlot = Formations.orient(
                Formations.slots(orders.get(target.team).formation()).get(target.base.slot()), target.team);
        Body best = null;
        double bestD = Double.MAX_VALUE;
        for (Body b : team(team)) {
            if (b.keeper()) continue;
            FormationSlot own = Formations.orient(Formations.slots(orders.get(team).formation()).get(b.base.slot()), team);
            double d = Pitch.meters(own.x(), own.y(), targetSlot.x(), targetSlot.y());
            if (d < bestD) {
                bestD = d;
                best = b;
            }
        }
        markers[team.ordinal()] = best;
        return best;
    }

    /** Walks for at least {@code seconds}, then until the taker reaches the ball (or the round ends). */
    private void walkUntilTaken(int seconds) {
        walk(seconds);
        while (t < endSecond && Pitch.meters(restartTaker.x, restartTaker.y, restartSpotX, restartSpotY) > 0.5) walk(2);
        Body taker = restartTaker;
        restartTaker = null;
        onlyTakerMoves = false;
        giveBall(taker, taker.x, taker.y);
    }

    private void giveBall(Body b, double x, double y) {
        b.x = Pitch.clamp(x, 0, Pitch.SIZE);
        b.y = Pitch.clamp(y, 0, Pitch.SIZE);
        holder = b;
        possession = b.team;
        ballX = b.x;
        ballY = b.y;
    }

    private void applyRestart(Restart restart) {
        EngineBalanceConfig.Timing tm = config.timing();
        switch (restart) {
            case NONE -> {
            }
            case GOAL -> kickoffAfterGoal(possession.opponent());
            case GOAL_KICK -> {
                TeamId defending = possession.opponent();
                Body keeper = keeper(defending);
                broadcast.phase(Phase.GOAL_KICK, defending);
                giveBall(keeper, keeper.x, keeper.y);
                exclusionTeam = defending;
                exclusionPenaltyArea = true;
                restartEvent("GOAL_KICK", keeper);
                advance(tm.goalKick(), defending, ballX);
            }
            case KEEPER_HOLD -> {
                broadcast.phase(Phase.KEEPER_BALL, possession);
                advance(tm.keeperHold(), possession, ballX);
            }
            case THROW_IN -> {
                broadcast.phase(Phase.THROW_IN, possession);
                exclude(possession, config.restarts().throwInDistanceMeters());
                double spotX = restartSpotX;
                double spotY = restartSpotY;
                walkUntilTaken(tm.throwIn());
                waitForDistance();
                if (cutShort(Restart.THROW_IN, holder, spotX, spotY)) return;
                restartEvent("THROW_IN", holder);
            }
            case OFFSIDE -> {
                broadcast.phase(Phase.OFFSIDE, possession);
                exclude(possession, config.restarts().freeKickDistanceMeters());
                restartEvent("OFFSIDE_FREE_KICK", holder);
                advance(tm.offsideRestart(), possession, ballX);
            }
            case CORNER -> corner(cornerTeam);
            case FREE_KICK -> freeKick();
            case PENALTY -> penalty();
        }
    }

    // ---------------------------------------------------------------- set pieces (D-059)

    private boolean inPenaltyArea(Body b) {
        return b.relX() >= Pitch.SIZE - Pitch.unitsX(16.5) && Math.abs(b.relY() - 5000) <= 20.16 / Pitch.WIDTH_M * Pitch.SIZE;
    }

    /** Best header of {@code team} standing in the penalty area that {@code attack} is attacking. */
    private Body bestInBox(TeamId team, TeamId attack, Body except) {
        Body inBox = best(team, except, Body::heading, b -> {
            double rx = Pitch.rel(attack, b.x);
            return rx >= Pitch.SIZE - Pitch.unitsX(16.5) && Math.abs(Pitch.rel(attack, b.y) - 5000) <= 20.16 / Pitch.WIDTH_M * Pitch.SIZE;
        });
        return inBox != null ? inBox : best(team, except, Body::heading);
    }

    private Body best(TeamId team, Body except, java.util.function.ToIntFunction<Body> rating) {
        return best(team, except, rating, b -> true);
    }

    private Body best(TeamId team, Body except, java.util.function.ToIntFunction<Body> rating,
                      java.util.function.Predicate<Body> eligible) {
        Body best = null;
        for (Body b : team(team)) {
            if (b.keeper() || b == except || !eligible.test(b)) continue;
            if (best == null || rating.applyAsInt(b) * b.fitness() > rating.applyAsInt(best) * best.fitness()) best = b;
        }
        return best;
    }

    private void corner(TeamId attack) {
        double flagY = Pitch.rel(attack, Pitch.rel(attack, ballY) < 5000 ? 50 : Pitch.SIZE - 50);
        double flagX = Pitch.rel(attack, Pitch.SIZE - 50);
        Body taker = Positioning.nearest(team(attack).stream().filter(b -> !b.keeper()).toList(), flagX, flagY);
        placeRestartBall(taker, flagX, flagY);
        broadcast.phase(Phase.CORNER, attack);
        exclude(attack, config.restarts().freeKickDistanceMeters());
        setPieceSetup = attack;
        walkUntilTaken(config.setPieces().cornerSeconds());
        waitForDistance();
        setPieceSetup = null;
        if (cutShort(Restart.CORNER, taker, flagX, flagY)) return;
        stats.corners[attack.ordinal()]++;
        restartEvent("CORNER", taker);
        delivery(attack, taker, "CORNER");
    }

    /**
     * Ball into the box: the attackers' best header in the box contests it with the defenders' best header in the box
     * (D-081); if nobody is in the box yet, the best header on each side.
     */
    private void delivery(TeamId attack, Body taker, String kind) {
        EngineBalanceConfig.SetPieces sp = config.setPieces();
        TeamId defending = attack.opponent();
        double x = Pitch.rel(attack, 9300);
        double y = Pitch.rel(attack, 5000 + rng.symmetric(1200));
        Body attacker = bestInBox(attack, attack, taker);
        Body defender = bestInBox(defending, attack, null);
        // Both attack the ball while it is in the air; neither may cover more ground than collectSeconds allows.
        double gap = approach(attacker, x, y) - approach(defender, Pitch.rel(attack, Pitch.rel(attack, x) + 100), y);
        double p = Models.sigmoid(sp.deliveryBias() + sp.duelSkill()
                * (attacker.heading() * attacker.fitness() - defender.heading() * defender.fitness()) / 20.0
                - sp.arrivalGapPerMeter() * gap);
        boolean won = rng.next() < p;
        Option cross = new Option(Option.Kind.CROSS, attacker, x, y, Pitch.meters(taker.x, taker.y, x, y),
                laneOpenness(taker, x, y), shotPressureOn(attacker), 0, 0, p, 0);
        SortedMap<String, Object> e = passEvidence(taker, cross);
        e.put("receiverPressure", r3(cross.receiverPressure()));
        e.put("setPiece", kind);
        e.put("completed", won);
        String passId = emit(EventType.PASS, attack, taker, attacker, point(taker.x, taker.y), point(x, y), null, e);
        stats.passesAttempted[attack.ordinal()]++;
        if (won) {
            stats.passesCompleted[attack.ordinal()]++;
            giveBall(attacker, attacker.x, attacker.y);
            shootSetPiece(attacker, kind, true);
        } else {
            looseBall(defending, Pitch.rel(attack, 7600), y, passId, List.of(attacker, defender));
        }
    }

    /** Moves {@code b} toward (x, y) within collectSeconds of top speed; returns the metres still left. */
    private double approach(Body b, double x, double y) {
        double distance = Pitch.meters(b.x, b.y, x, y);
        double reach = b.topSpeed() * config.movement().collectSeconds();
        double f = distance <= reach || distance == 0 ? 1 : reach / distance;
        b.x += (x - b.x) * f;
        b.y += (y - b.y) * f;
        Stamina.drain(config.stamina(), b, 0, Math.min(distance, reach));
        return Math.max(0, distance - reach);
    }

    private void freeKick() {
        EngineBalanceConfig.SetPieces sp = config.setPieces();
        Body taker = holder;
        TeamId attack = taker.team;
        double spotX = ballX;
        double spotY = ballY;
        broadcast.phase(Phase.FREE_KICK, attack);
        exclude(attack, config.restarts().freeKickDistanceMeters());
        boolean dangerous = taker.relX() >= sp.freeKickMinRelX() && Math.abs(taker.relY() - 5000) <= sp.freeKickMaxLateral();
        if (!dangerous) {
            walk(sp.freeKickSeconds());
            waitForDistance();
            if (cutShort(Restart.FREE_KICK, taker, spotX, spotY)) return;
            restartEvent("FREE_KICK", taker);
            return;
        }
        if (rng.next() < sp.directFreeKickShare()) {
            // The wall forms 9.15 m away while the taker waits over the ball.
            walk(sp.freeKickSeconds());
            waitForDistance();
            if (cutShort(Restart.FREE_KICK, taker, spotX, spotY)) return;
            restartEvent("FREE_KICK", taker);
            shootSetPiece(taker, "FREE_KICK", false);
        } else {
            setPieceSetup = attack;
            walk(sp.freeKickSeconds());
            waitForDistance();
            setPieceSetup = null;
            if (cutShort(Restart.FREE_KICK, taker, spotX, spotY)) return;
            restartEvent("FREE_KICK", taker);
            delivery(attack, taker, "FREE_KICK");
        }
    }

    private void penalty() {
        Body taker = holder;
        placeRestartBall(taker, Pitch.rel(taker.team, Pitch.SIZE - Pitch.unitsX(11)), Pitch.rel(taker.team, 5000));
        broadcast.phase(Phase.PENALTY, taker.team);
        onlyTakerMoves = true;
        walkUntilTaken(config.setPieces().penaltySeconds());
        if (cutShort(Restart.PENALTY, taker, restartSpotX, restartSpotY)) return;
        restartEvent("PENALTY", taker);
        shootSetPiece(taker, "PENALTY", false);
    }

    private void shootSetPiece(Body shooter, String kind, boolean header) {
        EngineBalanceConfig.SetPieces sp = config.setPieces();
        EngineBalanceConfig.Shooting s = config.shooting();
        int shotStopping = keeper(shooter.team.opponent()).gk().shotStopping();
        double q;
        if (kind.equals("PENALTY")) {
            q = Models.sigmoid(sp.penaltyBias() + s.finishing() * Models.skill(shooter.finishing(), shooter.fitness())
                    - s.keeper() * (shotStopping - 75) / 10.0);
        } else {
            double pressure = header ? sp.boxPressure() : 0;
            int blockers = header ? sp.boxBlockers() : 0;
            double open = Models.chanceQuality(s, shooter.relX(), shooter.relY(), pressure, blockers,
                    header ? shooter.heading() : shooter.finishing(), shooter.fitness(), shotStopping);
            q = Models.sigmoid(Models.logit(open) - (header ? sp.headerPenalty() : sp.wallPenalty()));
        }
        Option shot = new Option(Option.Kind.SHOT, null, Pitch.rel(shooter.team, Pitch.SIZE), Pitch.rel(shooter.team, 5000),
                Models.distanceToGoalM(shooter.relX(), shooter.relY()), 1, 0, 0, q, q, 0);
        setPieceKind = kind;
        setPieceHeader = header;
        Restart next = shoot(shooter, shot, rng.next());
        setPieceKind = null;
        setPieceHeader = false;
        applyRestart(next);
    }

    /**
     * Start of each half: both sides line up in kickoff shape. This happens before play (0', 45') and is the only
     * place players are placed rather than walked (D-064).
     */
    private void kickoff(TeamId kicking) {
        for (Body b : bodies) {
            double[] anchor = Positioning.kickoffAnchor(this, b, kicking);
            b.x = anchor[0];
            b.y = anchor[1];
            b.targetX = b.x;
            b.targetY = b.y;
        }
        Body kicker = kicker(kicking);
        giveBall(kicker, centreSpotX(kicking), 5000);
        restartEvent("KICKOFF", kicker);
    }

    /** After a goal both sides walk back into kickoff shape during the celebration; the kicker walks to the spot. */
    private void kickoffAfterGoal(TeamId kicking) {
        Body kicker = kicker(kicking);
        placeRestartBall(kicker, centreSpotX(kicking), 5000);
        broadcast.phase(Phase.KICKOFF, kicking);
        kickoffSetup = kicking;
        walkUntilTaken(config.timing().goalRestart());
        kickoffSetup = null;
        restartEvent("KICKOFF", kicker);
    }

    private double centreSpotX(TeamId kicking) {
        return Pitch.rel(kicking, 4950);
    }

    /** The kicking side's most advanced outfielder in kickoff shape. */
    private Body kicker(TeamId kicking) {
        Body kicker = null;
        double best = Double.NEGATIVE_INFINITY;
        for (Body b : team(kicking)) {
            if (b.keeper()) continue;
            double x = Pitch.rel(kicking, Positioning.kickoffAnchor(this, b, kicking)[0]);
            if (x > best) {
                best = x;
                kicker = b;
            }
        }
        return kicker;
    }

    private void substitutionEvent(Changes.Made m) {
        Body on = body(m.inId());
        SortedMap<String, Object> e = new TreeMap<>();
        e.put("outId", m.outId());
        e.put("slot", m.slot());
        e.put("position", on.position().name());
        emit(EventType.SUBSTITUTION, m.team(), on, null, point(on.x, on.y), null, null, e);
    }

    private void restartEvent(String restart, Body taker) {
        SortedMap<String, Object> e = new TreeMap<>();
        e.put("restart", restart);
        emit(EventType.RESTART, taker.team, taker, null, point(taker.x, taker.y), null, null, e);
        // Goal kicks and offside free kicks are announced before the wait; every other restart is taken right now.
        if (!restart.equals("GOAL_KICK") && !restart.equals("OFFSIDE_FREE_KICK")) {
            broadcast.phase(Phase.PLAY, null);
            exclusionTeam = null;
        }
        // Keyframe at the moment each restart is taken, so set-up movement is visible (and checkable) in the replay.
        frame(lastEventId());
    }

    // ---------------------------------------------------------------- recording

    private String emit(EventType type, TeamId team, Body actor, Body target, Point from, Point to, String causeId,
                        SortedMap<String, Object> evidence) {
        String id = "r" + start.roundIndex() + "-e" + sequence;
        SortedMap<String, Object> frozen = Collections.unmodifiableSortedMap(new TreeMap<>(evidence));
        MatchEvent event = new MatchEvent(id, t, sequence, type, team, actor == null ? null : actor.id(),
                target == null ? null : target.id(), from, to, causeId, frozen, ReasonCodes.derive(type, frozen));
        events.add(event);
        broadcast.onEvent(event);
        sequence++;
        return id;
    }

    private String lastEventId() {
        return events.get(events.size() - 1).id();
    }

    private void recordDecision(String eventId, Body h, List<Option> options, double[] p, int chosen,
                                double success, double roll) {
        List<PrivateAudit.OptionScore> scores = new ArrayList<>();
        for (int i = 0; i < options.size(); i++) {
            scores.add(new PrivateAudit.OptionScore(options.get(i).label(), r3(options.get(i).utility()), r3(p[i])));
        }
        decisions.add(new PrivateAudit.DecisionTrace(eventId, h.id(), List.copyOf(scores), chosen, r3(success), r3(roll)));
    }

    private void frame(String eventId) {
        List<ReplayFrame.PlayerPosition> positions = new ArrayList<>();
        for (Body b : bodies) positions.add(new ReplayFrame.PlayerPosition(b.id(), round(b.x), round(b.y)));
        frames.add(new ReplayFrame(eventId, t, point(ballX, ballY), possession, List.copyOf(positions)));
    }

    private static int round(double v) {
        return (int) Math.max(0, Math.min(Pitch.SIZE, Math.round(v)));
    }

    private static Point point(double x, double y) {
        return new Point(round(x), round(y));
    }

    private static double r1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    private static double r3(double v) {
        return Math.round(v * 1000) / 1000.0;
    }

    // ---------------------------------------------------------------- outputs

    MatchState nextState() {
        List<PlayerState> players = new ArrayList<>();
        for (Body b : bodies) {
            PlayerState p = b.base;
            int x = round(b.x);
            int y = round(b.y);
            String role = Formations.slots(orders.get(b.team).formation()).get(p.slot()).role();
            players.add(new PlayerState(p.id(), p.name(), p.teamId(), p.position(), p.slot(), role,
                    Pitch.zoneOf(b.team, x, y), x, y, (int) Math.round(Math.max(0, Math.min(10000, b.energy))),
                    p.attributes(), p.naturalPosition()));
        }
        Ball ball = pendingRestart != null ? new Ball(pendingRestart.spotX(), pendingRestart.spotY(), pendingRestart.takerId())
                : holder == null ? new Ball(round(ballX), round(ballY), null)
                : new Ball(round(holder.x), round(holder.y), holder.id());
        return new MatchState(start.engineVersion(), start.balanceVersion(), start.roundIndex() + 1, endSecond,
                PerTeam.of(score[0], score[1]), ball, possession, players, orders, start.firstHalfKickoff(), rng.state(),
                pendingRestart, start.benches());
    }

    List<MatchEvent> events() {
        return List.copyOf(events);
    }

    List<ReplayFrame> replay() {
        return List.copyOf(frames);
    }

    Broadcast broadcast() {
        return broadcast.result();
    }

    PrivateAudit audit() {
        return new PrivateAudit(orders, rngStart, rng.state(), config.version(), config.hash(), List.copyOf(decisions));
    }

    RoundSummary summary() {
        List<RoundSummary.KeyEvent> keys = new ArrayList<>();
        for (MatchEvent e : events) {
            boolean key = switch (e.type()) {
                case GOAL, SHOT, SAVE, SUBSTITUTION -> true;
                case INTERCEPTION, TURNOVER -> e.reasonCodes().contains("DANGEROUS_TURNOVER");
                case PASS -> e.reasonCodes().contains("OFFSIDE_ON_RUN_BEHIND");
                case RESTART -> e.reasonCodes().contains("PENALTY");
                default -> false;
            };
            if (key) {
                List<String> explanations = e.type() == EventType.TURNOVER || e.type() == EventType.INTERCEPTION
                        ? List.of(ReasonCodes.regainText(e))
                        : e.reasonCodes().stream().map(ReasonCodes::text).toList();
                keys.add(new RoundSummary.KeyEvent(e.id(), e.second(), e.type(), e.teamId(), e.actorId(),
                        e.reasonCodes(), explanations));
            }
        }
        return new RoundSummary(start.roundIndex(), start.simulatedSecond(), endSecond,
                stats.pair(stats.goals), stats.pair(stats.shots), stats.pair(stats.onTarget),
                PerTeam.of(r3(stats.chanceQuality[0]), r3(stats.chanceQuality[1])),
                stats.pair(stats.possession), stats.pair(stats.opponentHalf),
                stats.pair(stats.passesAttempted), stats.pair(stats.passesCompleted),
                PerTeam.of(stats.lostByBand[0], stats.lostByBand[1]), stats.pair(stats.corners), stats.pair(stats.fouls),
                List.copyOf(keys));
    }

    private static final class Stats {
        final int[] goals = new int[2];
        final int[] shots = new int[2];
        final int[] onTarget = new int[2];
        final double[] chanceQuality = new double[2];
        final int[] possession = new int[2];
        final int[] opponentHalf = new int[2];
        final int[] passesAttempted = new int[2];
        final int[] passesCompleted = new int[2];
        final RoundSummary.BandCounts[] lostByBand = {RoundSummary.BandCounts.ZERO, RoundSummary.BandCounts.ZERO};
        final int[] corners = new int[2];
        final int[] fouls = new int[2];

        PerTeam<Integer> pair(int[] values) {
            return PerTeam.of(values[0], values[1]);
        }
    }
}
