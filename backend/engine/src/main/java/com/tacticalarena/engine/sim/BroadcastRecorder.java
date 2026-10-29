package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.model.Broadcast;
import com.tacticalarena.engine.model.Broadcast.BallState;
import com.tacticalarena.engine.model.Broadcast.FlightKind;
import com.tacticalarena.engine.model.Broadcast.Phase;
import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.Point;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.pitch.Pitch;

import java.util.ArrayList;
import java.util.List;

/**
 * Records the viewer-only {@link Broadcast} track (D-076). It reads the simulation and never writes to it: no random
 * draws, no position or state changes. Outcomes are therefore identical with or without it.
 *
 * <p>The simulation resolves each action instantly (ball to the receiver, tackler onto the ball) and then moves all
 * players for the action's duration. Here the instant part is laid out over the start of that movement window: the
 * ball travels along the events' points at a ball's speed, and anyone the resolution repositioned eases from where
 * the viewer last saw him onto his engine path by the time the ball arrives. Everything else follows the engine's own
 * straight-line, constant-speed movement exactly.
 */
final class BroadcastRecorder {
    // Display speeds in m/s: staging only, never read by the simulation, so they are not balance coefficients.
    private static final double PASS_MPS = 16;
    private static final double LONG_MPS = 21;
    private static final double THROUGH_MPS = 18;
    private static final double CROSS_MPS = 20;
    private static final double CLEARANCE_MPS = 22;
    private static final double SHOT_MPS = 28;
    private static final double HEADER_MPS = 14;
    private static final double CARRY_MPS = 6.5;
    private static final double LOOSE_MPS = 12;
    /** A resolution's instant repositioning (collecting, set-piece duels) is shown at no more than a sprint. */
    private static final double JUMP_MPS = 7.5;
    /** Staging uses at most this share of the following movement window, so the ball settles before the next action. */
    private static final double MAX_WINDOW_SHARE = 0.9;
    private static final double SAME_POINT_M = 0.5;
    /** Even a touch of a metre or two is visible as movement, never as a jump. */
    private static final double MIN_FLIGHT_SECONDS = 0.2;
    /** Display-only exit points for shots that miss (the engine does not model where a miss went), in metres. */
    private static final double WIDE_MISS_M = Pitch.GOAL_WIDTH_M / 2 + 2.5;
    private static final double DEFLECTED_MISS_M = Pitch.GOAL_WIDTH_M / 2 + 6;

    private record Marker(Phase phase, TeamId team) {
    }

    /** {@code order} is the planning sequence, which orders cuts and phase changes at the same instant. */
    private record BallSeg(int order, double t0, double t1, double fromX, double fromY, double toX, double toY) {
    }

    private record PhaseKey(int order, double tau, Phase phase, TeamId team) {
    }

    /** A moment to record; {@code cutOrder} is the cut it shows the moment before, or {@link Integer#MAX_VALUE}. */
    private record Sample(double at, int cutOrder) {
    }

    private record PendingFlight(String eventId, FlightKind kind, double t0, double t1, Point from, Point to,
                                 boolean completed) {
    }

    private record PendingCue(double tau, String eventId) {
    }

    private final Sim sim;
    private final List<String> ids = new ArrayList<>();
    private final int n;

    // What the viewer shows at the end of the last recorded window.
    private final double[] shownX;
    private final double[] shownY;
    private double ballX;
    private double ballY;
    private boolean ballOut;
    private Phase phase = Phase.PLAY;
    private TeamId phaseTeam;

    private final List<Object> pending = new ArrayList<>();
    private final List<Broadcast.Frame> frames = new ArrayList<>();
    private final List<Broadcast.Flight> flights = new ArrayList<>();
    private final List<Broadcast.Cue> cues = new ArrayList<>();

    // Plan of the window between begin() and end().
    private int windowStart;
    private final double[] s1x;
    private final double[] s1y;
    private Body s1Holder;
    private double s1BallX;
    private double s1BallY;
    private final List<BallSeg> segs = new ArrayList<>();
    private final List<PhaseKey> phaseKeys = new ArrayList<>();
    private final List<PendingFlight> planFlights = new ArrayList<>();
    private final List<PendingCue> planCues = new ArrayList<>();
    private double staging;
    private boolean endsOut;

    BroadcastRecorder(Sim sim) {
        this.sim = sim;
        for (Body b : sim.bodies) ids.add(b.id());
        this.n = ids.size();
        this.shownX = new double[n];
        this.shownY = new double[n];
        this.s1x = new double[n];
        this.s1y = new double[n];
    }

    void onEvent(MatchEvent e) {
        pending.add(e);
    }

    /** A stoppage or set piece begins ({@code team} takes it), or play resumes ({@link Phase#PLAY}). */
    void phase(Phase next, TeamId team) {
        pending.add(new Marker(next, team));
    }

    /** Start of the round: line-ups at 0' and 45' are placed, not walked, so this is a cut. */
    void start() {
        for (int i = 0; i < n; i++) {
            Body b = sim.bodies.get(i);
            shownX[i] = b.x;
            shownY[i] = b.y;
        }
        ballX = sim.ballX;
        ballY = sim.ballY;
        for (Object item : pending) {
            if (item instanceof MatchEvent e) cues.add(new Broadcast.Cue(sim.t * 10, e.id()));
        }
        pending.clear();
        phase = Phase.PLAY;
        frames.add(frame(sim.t * 10, shownX, shownY, ballX, ballY, BallState.HELD, holderId(sim.holder)));
    }

    /** Lays out everything resolved since the last window; call right before players move. */
    void begin() {
        windowStart = sim.t;
        for (int i = 0; i < n; i++) {
            Body b = sim.bodies.get(i);
            s1x[i] = b.x;
            s1y[i] = b.y;
        }
        s1Holder = sim.holder;
        s1BallX = sim.ballX;
        s1BallY = sim.ballY;
        segs.clear();
        phaseKeys.clear();
        planFlights.clear();
        planCues.clear();
        plan();
    }

    /** Records the window once players have moved for {@code dt} seconds ({@code moved} false: nobody moved). */
    void end(int dt, boolean moved) {
        Window win = new Window(dt, moved);
        for (PendingFlight f : planFlights) {
            double t0 = grid(f.t0 * win.k);
            double t1 = dt == 0 ? t0 : Math.max(t0 + 0.1, grid(f.t1 * win.k));
            flights.add(new Broadcast.Flight(f.eventId, f.kind, ds(t0), ds(t1), f.from, f.to, f.completed));
        }
        for (PendingCue c : planCues) cues.add(new Broadcast.Cue(ds(c.tau * win.k), c.eventId));

        Broadcast.Frame last = null;
        for (Sample sample : win.sampleTimes()) {
            Broadcast.Frame fr = win.frameAt(sample.at, sample.cutOrder);
            if (!fr.equals(last)) frames.add(fr);
            last = fr;
        }
        for (int i = 0; i < n; i++) {
            shownX[i] = win.s2x[i];
            shownY[i] = win.s2y[i];
        }
        if (last != null) {
            ballX = last.ball().x();
            ballY = last.ball().y();
            phase = last.phase();
            phaseTeam = last.phaseTeam();
        }
        ballOut = endsOut;
    }

    /** One movement window: the engine's paths plus the staged ball, phases and eased repositioning. */
    private final class Window {
        final int dt;
        final boolean moved;
        /** Time compression so the staging fits in the window. */
        final double k;
        /** End of the staged ball movement (seconds into the window). */
        final double w;
        final double[] s2x = new double[n];
        final double[] s2y = new double[n];
        final double[] delay = new double[n];
        final double[] travel = new double[n];
        /** Seconds over which a resolution's instant repositioning is eased onto the engine path; 0 = none. */
        final double[] blend = new double[n];
        final List<BallSeg> segments = new ArrayList<>();
        final List<PhaseKey> keys = new ArrayList<>();
        final int holder;
        final double[] xs = new double[n];
        final double[] ys = new double[n];

        Window(int dt, boolean moved) {
            this.dt = dt;
            this.moved = moved;
            this.k = staging > dt * MAX_WINDOW_SHARE && staging > 0 ? dt * MAX_WINDOW_SHARE / staging : 1;
            this.w = staging * k;
            this.holder = s1Holder == null ? -1 : sim.bodies.indexOf(s1Holder);
            for (int i = 0; i < n; i++) {
                Body b = sim.bodies.get(i);
                s2x[i] = moved ? b.x : s1x[i];
                s2y[i] = moved ? b.y : s1y[i];
                delay[i] = moved ? b.motionDelay : 0;
                double meters = Pitch.meters(s1x[i], s1y[i], s2x[i], s2y[i]);
                travel[i] = moved && b.motionSpeed > 0 ? meters / b.motionSpeed : 0;
                double jump = Pitch.meters(shownX[i], shownY[i], s1x[i], s1y[i]);
                blend[i] = jump < 1e-6 ? 0 : Math.min(dt, Math.max(w, jump / JUMP_MPS));
            }
            // Snapped to the 0.1 s grid frames are stored on, so two samples in one tenth always agree.
            for (BallSeg s : segs) {
                double t0 = grid(s.t0 * k);
                double t1 = s.t1 == s.t0 || dt == 0 ? t0 : Math.max(t0 + 0.1, grid(s.t1 * k));
                segments.add(new BallSeg(s.order, t0, t1, s.fromX, s.fromY, s.toX, s.toY));
            }
            for (PhaseKey p : phaseKeys) keys.add(new PhaseKey(p.order, grid(p.tau * k), p.phase, p.team));
        }

        /** Window start, every flight boundary (and the moment before each cut), every phase change, each second, end. */
        List<Sample> sampleTimes() {
            int after = Integer.MAX_VALUE;
            List<Sample> samples = new ArrayList<>();
            if (dt == 0) samples.add(new Sample(0, Integer.MIN_VALUE));
            samples.add(new Sample(0, after));
            for (BallSeg s : segments) {
                if (s.t0 == s.t1) samples.add(new Sample(s.t0, s.order));
                samples.add(new Sample(s.t0, after));
                samples.add(new Sample(s.t1, after));
            }
            for (PhaseKey p : keys) samples.add(new Sample(p.tau, after));
            for (int s = 1; s < dt; s++) samples.add(new Sample(s, after));
            samples.add(new Sample(dt, after));
            samples.sort((a, b) -> a.at != b.at ? Double.compare(a.at, b.at) : Integer.compare(a.cutOrder, b.cutOrder));
            return samples;
        }

        Broadcast.Frame frameAt(double at, int cutOrder) {
            placePlayers(at, cutOrder == Integer.MIN_VALUE);
            PhaseKey p = phaseAt(at, cutOrder);
            double[] ball = ballAt(at, cutOrder);
            boolean flying = ball[2] == 1;
            BallState state;
            String holderId = null;
            if (flying) {
                state = BallState.IN_FLIGHT;
            } else if (p.phase == Phase.BALL_OUT || p.phase == Phase.GOAL) {
                state = BallState.OUT_OF_PLAY;
            } else if (p.phase == Phase.PLAY) {
                state = BallState.HELD;
                // The ball waits where it stopped until the new holder has reached it.
                if (holder >= 0 && at >= Math.max(w, blend[holder])) {
                    ball[0] = xs[holder];
                    ball[1] = ys[holder];
                    holderId = s1Holder.id();
                }
            } else {
                boolean atBall = holder >= 0 && Pitch.meters(xs[holder], ys[holder], ball[0], ball[1]) <= 1.5;
                state = atBall ? BallState.HELD : BallState.PLACED;
                holderId = atBall ? s1Holder.id() : null;
            }
            return new Broadcast.Frame(ds(at), point(ball[0], ball[1]), state, holderId, p.phase, p.team, xy(xs, ys));
        }

        /**
         * Engine path (straight line at constant speed after any reaction delay) plus the remaining eased offset;
         * {@code beforeInstant}: where the viewer last saw everyone, before an instant (end-of-round) resolution.
         */
        private void placePlayers(double at, boolean beforeInstant) {
            for (int i = 0; i < n; i++) {
                double f = 0;
                if (moved) f = travel[i] > 0 ? clamp((at - delay[i]) / travel[i]) : 1;
                double remain;
                if (blend[i] > 0) remain = Math.max(0, 1 - at / blend[i]);
                else remain = dt == 0 && beforeInstant ? 1 : 0;
                xs[i] = s1x[i] + (s2x[i] - s1x[i]) * f + (shownX[i] - s1x[i]) * remain;
                ys[i] = s1y[i] + (s2y[i] - s1y[i]) * f + (shownY[i] - s1y[i]) * remain;
            }
        }

        /** Just before a cut, changes planned after it do not show yet (e.g. ball out, then placed for the corner). */
        private PhaseKey phaseAt(double at, int cutOrder) {
            PhaseKey current = new PhaseKey(-1, 0, phase, phaseTeam);
            for (PhaseKey key : keys) {
                if (key.tau < at || (key.tau == at && key.order < cutOrder)) current = key;
            }
            return current;
        }

        /** {x, y, 1 if travelling}; just before a cut, the ball has not been placed yet. */
        private double[] ballAt(double at, int cutOrder) {
            double[] ball = {ballX, ballY, 0};
            for (BallSeg s : segments) {
                boolean cutNotYet = at == s.t0 && s.order >= cutOrder;
                if (at < s.t0 || cutNotYet) return ball;
                if (at < s.t1) {
                    double f = (at - s.t0) / (s.t1 - s.t0);
                    return new double[]{s.fromX + (s.toX - s.fromX) * f, s.fromY + (s.toY - s.fromY) * f, 1};
                }
                ball[0] = s.toX;
                ball[1] = s.toY;
            }
            return ball;
        }
    }

    /** Stages anything still pending at the end of the round (resolved at the final whistle). */
    void finish() {
        if (pending.isEmpty()) return;
        begin();
        end(0, false);
    }

    Broadcast result() {
        return new Broadcast(List.copyOf(ids), List.copyOf(frames), List.copyOf(flights), List.copyOf(cues));
    }

    // ---------------------------------------------------------------- planning

    private double cx;
    private double cy;
    /** Staging clock while planning, seconds into the window. */
    private double clock;
    private boolean dead;
    private int order;

    private void plan() {
        cx = ballX;
        cy = ballY;
        clock = 0;
        order = 0;
        dead = ballOut;
        List<Object> items = new ArrayList<>(pending);
        pending.clear();
        for (int i = 0; i < items.size(); i++) {
            Object item = items.get(i);
            if (item instanceof Marker m) {
                if (placesBall(m.phase)) snap(s1BallX, s1BallY);
                mark(m.phase, m.team);
                if (m.phase == Phase.PLAY || placesBall(m.phase)) dead = false;
                continue;
            }
            MatchEvent e = (MatchEvent) item;
            // An action is narrated once the ball has reached the player making it.
            if (startsFromBall(e)) join(e.from());
            planCues.add(new PendingCue(clock, e.id()));
            MatchEvent next = nextEvent(items, i);
            switch (e.type()) {
                case PASS -> pass(e, next);
                case DRIBBLE -> {
                    if (flag(e, "completed")) {
                        join(e.from());
                        fly(e.id(), FlightKind.CARRY, e.to().x(), e.to().y(), CARRY_MPS, true);
                    }
                    if (flag(e, "foul")) {
                        mark(Phase.FOUL, e.teamId());
                        dead = false;
                    }
                }
                case SHOT -> shot(e, next);
                case SAVE -> {
                    if (Boolean.TRUE.equals(e.evidence().get("parriedOut"))) {
                        double[] exit = missPoint(e.teamId().opponent(), cy, DEFLECTED_MISS_M);
                        fly(null, FlightKind.LOOSE, exit[0], exit[1], LOOSE_MPS, false);
                        mark(Phase.BALL_OUT, e.teamId());
                        dead = true;
                    }
                }
                case INTERCEPTION, TURNOVER -> {
                    if (!dead && e.to() != null) moveLoose(e.to().x(), e.to().y());
                }
                case RESTART -> {
                    if (e.from() != null) snap(e.from().x(), e.from().y());
                    dead = false;
                }
                default -> {
                    // GOAL, FATIGUE and MOVE do not move the ball.
                }
            }
        }
        // In play the ball ends with whoever the engine gave it to.
        if (!dead && currentPhase() == Phase.PLAY && s1Holder != null) moveLoose(s1BallX, s1BallY);
        staging = clock;
        endsOut = dead;
    }

    private void pass(MatchEvent e, MatchEvent next) {
        join(e.from());
        boolean completed = flag(e, "completed");
        Point end = e.to();
        if (!completed && next != null && next.type() == EventType.INTERCEPTION && next.to() != null) end = next.to();
        String passType = String.valueOf(e.evidence().get("passType"));
        FlightKind kind;
        double speed;
        switch (passType) {
            case "LONG", "SWITCH" -> {
                kind = FlightKind.LONG_BALL;
                speed = LONG_MPS;
            }
            case "THROUGH" -> {
                kind = FlightKind.THROUGH_BALL;
                speed = THROUGH_MPS;
            }
            case "CROSS" -> {
                kind = FlightKind.CROSS;
                speed = CROSS_MPS;
            }
            case "CLEARANCE" -> {
                kind = FlightKind.CLEARANCE;
                speed = CLEARANCE_MPS;
            }
            default -> {
                kind = FlightKind.PASS;
                speed = PASS_MPS;
            }
        }
        fly(e.id(), kind, end.x(), end.y(), speed, completed);
        if (flag(e, "outOfPlay")) {
            mark(Phase.BALL_OUT, e.teamId());
            dead = true;
        }
        if (flag(e, "offside")) mark(Phase.OFFSIDE, e.teamId().opponent());
    }

    private void shot(MatchEvent e, MatchEvent next) {
        join(e.from());
        String outcome = String.valueOf(e.evidence().get("outcome"));
        TeamId attack = e.teamId();
        double endX = e.to().x();
        double endY = e.to().y();
        if (outcome.equals("SAVED") && next != null && next.type() == EventType.SAVE && next.from() != null) {
            endX = next.from().x();
            endY = next.from().y();
        } else if (outcome.equals("MISSED")) {
            double[] exit = missPoint(attack, cy, flag(e, "deflected") ? DEFLECTED_MISS_M : WIDE_MISS_M);
            endX = exit[0];
            endY = exit[1];
        }
        fly(e.id(), FlightKind.SHOT, endX, endY, flag(e, "header") ? HEADER_MPS : SHOT_MPS, outcome.equals("GOAL"));
        if (outcome.equals("GOAL")) {
            mark(Phase.GOAL, attack);
            dead = true;
        } else if (outcome.equals("MISSED")) {
            mark(Phase.BALL_OUT, attack.opponent());
            dead = true;
        }
    }

    /** On the attacked goal line, wide of the post on the shooter's side. */
    private static double[] missPoint(TeamId attack, double shooterY, double metresFromCentre) {
        double side = Pitch.rel(attack, shooterY) < 5000 ? -1 : 1;
        double relY = 5000 + side * metresFromCentre * Pitch.SIZE / Pitch.WIDTH_M;
        return new double[]{Pitch.rel(attack, Pitch.SIZE), Pitch.rel(attack, relY)};
    }

    /** The ball gets to the start of the next action: travels there in play, is placed there when dead. */
    private void join(Point from) {
        if (from == null) return;
        if (dead) snap(from.x(), from.y());
        else moveLoose(from.x(), from.y());
    }

    private void moveLoose(double x, double y) {
        if (Pitch.meters(cx, cy, x, y) <= SAME_POINT_M) return;
        fly(null, FlightKind.LOOSE, x, y, LOOSE_MPS, true);
    }

    private void fly(String eventId, FlightKind kind, double x, double y, double mps, boolean completed) {
        double meters = Pitch.meters(cx, cy, x, y);
        double t1 = clock + Math.max(MIN_FLIGHT_SECONDS, meters / mps);
        segs.add(new BallSeg(order++, clock, t1, cx, cy, x, y));
        planFlights.add(new PendingFlight(eventId, kind, clock, t1, point(cx, cy), point(x, y), completed));
        cx = x;
        cy = y;
        clock = t1;
    }

    /** Dead ball moved to a spot: no flight, a cut. */
    private void snap(double x, double y) {
        if (Pitch.meters(cx, cy, x, y) <= SAME_POINT_M) return;
        segs.add(new BallSeg(order++, clock, clock, cx, cy, x, y));
        cx = x;
        cy = y;
    }

    private void mark(Phase p, TeamId team) {
        phaseKeys.add(new PhaseKey(order++, clock, p, team));
    }

    private Phase currentPhase() {
        return phaseKeys.isEmpty() ? phase : phaseKeys.get(phaseKeys.size() - 1).phase;
    }

    /** Set pieces and restarts with the ball waiting at a spot the engine chose. */
    private static boolean placesBall(Phase p) {
        return switch (p) {
            case CORNER, THROW_IN, GOAL_KICK, FREE_KICK, PENALTY, KICKOFF, KEEPER_BALL, OFFSIDE -> true;
            default -> false;
        };
    }

    private static boolean startsFromBall(MatchEvent e) {
        return e.type() == EventType.PASS || e.type() == EventType.SHOT
                || (e.type() == EventType.DRIBBLE && flag(e, "completed"));
    }

    private static MatchEvent nextEvent(List<Object> items, int i) {
        for (int j = i + 1; j < items.size(); j++) {
            if (items.get(j) instanceof MatchEvent e) return e;
        }
        return null;
    }

    private static boolean flag(MatchEvent e, String key) {
        return Boolean.TRUE.equals(e.evidence().get(key));
    }

    // ---------------------------------------------------------------- output helpers

    private int ds(double tau) {
        return windowStart * 10 + (int) Math.round(tau * 10);
    }

    private Broadcast.Frame frame(int ds, double[] xs, double[] ys, double bx, double by, BallState state, String holder) {
        return new Broadcast.Frame(ds, point(bx, by), state, holder, phase, phaseTeam, xy(xs, ys));
    }

    private int[] xy(double[] xs, double[] ys) {
        int[] packed = new int[n * 2];
        for (int i = 0; i < n; i++) {
            packed[2 * i] = round(xs[i]);
            packed[2 * i + 1] = round(ys[i]);
        }
        return packed;
    }

    private static String holderId(Body b) {
        return b == null ? null : b.id();
    }

    private static double grid(double seconds) {
        return Math.round(seconds * 10) / 10.0;
    }

    private static double clamp(double v) {
        return v < 0 ? 0 : Math.min(1, v);
    }

    private static int round(double v) {
        return (int) Math.max(0, Math.min(Pitch.SIZE, Math.round(v)));
    }

    private static Point point(double x, double y) {
        return new Point(round(x), round(y));
    }
}
