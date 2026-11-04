package com.tacticalarena.lab;

import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.PrivateAudit;
import com.tacticalarena.engine.model.ReplayFrame;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.pitch.Pitch;
import com.tacticalarena.engine.policy.MatchRunner.PlayedMatch;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Where a side has the ball, who receives it there, how pressed the carrier is and what it leads to, by lane, from one
 * played match. Lanes are grouped in the side's own frame: wide (y below 2000 or above 8000), half-spaces (2000–4000,
 * 6000–8000) and centre (4000–6000). Bands: build-up (own half), attacking (to x 7400) and final third (beyond).
 * Read after full time for measurement only (lab, never a policy input); the decision traces are the private audit.
 */
final class LaneMetrics {
    static final String[] LANES = {"wide", "half", "centre"};
    static final String[] BANDS = {"build-up", "attacking", "final third"};
    static final String[] GROUPS = {"DEF", "MID", "ATT"};
    static final String[] WIDE_OPTIONS = {"PASS_SWITCH", "CROSS", "CUT_BACK"};

    private LaneMetrics() {
    }

    /** Lane group of a y in the side's own frame. */
    static int lane(double relY) {
        if (relY < 2000 || relY > 8000) return 0;
        if (relY < 4000 || relY > 6000) return 1;
        return 2;
    }

    static int band(double relX) {
        if (relX < 5000) return 0;
        return relX < 7400 ? 1 : 2;
    }

    static int group(Position p) {
        return switch (p) {
            case GK, CB, FB, WB -> 0;
            case DM, CM, AM -> 1;
            case W, ST -> 2;
        };
    }

    /** Named per-game values for one side; ratios are formed from the totals across games (see {@link LaneSuite}). */
    static Map<String, Double> of(PlayedMatch match, TeamId t) {
        Map<String, Double> m = new LinkedHashMap<>();
        Map<String, Position> positions = new HashMap<>();
        for (PlayerState p : match.finalState().players()) positions.put(p.id(), p.position());
        TeamId o = t.opponent();
        int us = match.finalState().score().get(t);
        int them = match.finalState().score().get(o);
        put(m, "points", us > them ? 1 : us == them ? 0.5 : 0);
        put(m, "goals", us);

        // Ball time with the ball, by lane x band of the ball (between consecutive recorded actions).
        double[][] time = new double[3][3];
        double possession = 0;
        for (RoundResult r : match.rounds()) {
            List<ReplayFrame> frames = r.replay();
            int end = r.publicSummary().toSecond();
            for (int i = 0; i < frames.size(); i++) {
                ReplayFrame f = frames.get(i);
                if (f.possessionTeamId() != t) continue;
                double dt = (i + 1 < frames.size() ? frames.get(i + 1).second() : end) - f.second();
                if (dt <= 0) continue;
                time[lane(Pitch.rel(t, f.ball().y()))][band(Pitch.rel(t, f.ball().x()))] += dt;
                possession += dt;
            }
        }
        put(m, "possessionSeconds", possession);
        for (int l = 0; l < 3; l++) for (int b = 0; b < 3; b++) put(m, "time." + LANES[l] + "." + BANDS[b], time[l][b]);

        // On-ball actions in open play.
        for (RoundResult r : match.rounds()) {
            int chainLane = -1; // lane of the side's last reception in the current possession; -1 none yet
            int assistLane = -1; // lane that last completed pass was played from
            boolean chainCross = false;
            for (MatchEvent e : r.events()) {
                boolean ours = e.teamId() == t;
                if (!ours) {
                    if (e.type() == EventType.PASS || e.type() == EventType.DRIBBLE || e.type() == EventType.SHOT
                            || e.type() == EventType.INTERCEPTION || e.type() == EventType.TURNOVER || e.type() == EventType.RESTART) {
                        chainLane = -1;
                        assistLane = -1;
                        chainCross = false;
                    }
                    continue;
                }
                Map<String, Object> ev = e.evidence();
                boolean setPiece = ev.containsKey("setPiece");
                if (e.type() == EventType.RESTART) {
                    chainLane = -1;
                    assistLane = -1;
                    chainCross = false;
                }
                if (e.type() == EventType.PASS && !setPiece && e.from() != null) {
                    String type = String.valueOf(ev.get("passType"));
                    if (type.equals("CLEARANCE") || type.equals("TOUCH")) continue;
                    int fromLane = lane(Pitch.rel(t, e.from().y()));
                    boolean done = Boolean.TRUE.equals(ev.get("completed"));
                    add(m, "passes." + LANES[fromLane], 1);
                    add(m, "passesDone." + LANES[fromLane], done ? 1 : 0);
                    if (!type.equals("CROSS")) {
                        add(m, "groundPasses." + LANES[fromLane], 1);
                        add(m, "groundPassesDone." + LANES[fromLane], done ? 1 : 0);
                    }
                    if (!done) add(m, "lost." + LANES[fromLane], 1);
                    add(m, "pressure." + LANES[fromLane], num(ev.get("passerPressure")));
                    add(m, "actions." + LANES[fromLane], 1);
                    if (e.to() != null && Math.abs(e.to().y() - e.from().y()) >= 4000) {
                        add(m, "switches", 1);
                        add(m, "switchesDone", done ? 1 : 0);
                    }
                    if (type.equals("CROSS")) {
                        add(m, "crosses", 1);
                        add(m, "crossesDone", done ? 1 : 0);
                    }
                    if (type.equals("CUTBACK")) add(m, "cutbacks", 1);
                    if (done && e.targetId() != null && e.to() != null) {
                        int l = lane(Pitch.rel(t, e.to().y()));
                        int b = band(Pitch.rel(t, e.to().x()));
                        add(m, "rec." + LANES[l], 1);
                        add(m, "rec." + LANES[l] + "." + BANDS[b], 1);
                        Position p = positions.get(e.targetId());
                        if (p != null) add(m, "rec." + LANES[l] + "." + GROUPS[group(p)], 1);
                        add(m, "recPressure." + LANES[l], num(ev.get("receiverPressure")));
                        add(m, "passesDoneFrom." + LANES[fromLane], 1);
                        chainLane = l;
                        assistLane = fromLane;
                        chainCross = type.equals("CROSS");
                    } else if (!done) {
                        chainLane = -1;
                        assistLane = -1;
                        chainCross = false;
                    }
                } else if (e.type() == EventType.DRIBBLE && e.from() != null) {
                    int l = lane(Pitch.rel(t, e.from().y()));
                    add(m, "dribbles." + LANES[l], 1);
                    add(m, "dribblesDone." + LANES[l], Boolean.TRUE.equals(ev.get("completed")) ? 1 : 0);
                    if (!Boolean.TRUE.equals(ev.get("completed"))) add(m, "lost." + LANES[l], 1);
                    add(m, "pressure." + LANES[l], num(ev.get("pressure")));
                    add(m, "actions." + LANES[l], 1);
                } else if (e.type() == EventType.SHOT && !setPiece && e.from() != null) {
                    double q = num(ev.get("chanceQuality"));
                    int shotLane = lane(Pitch.rel(t, e.from().y()));
                    add(m, "shots." + LANES[shotLane], 1);
                    add(m, "shotQuality." + LANES[shotLane], q);
                    String key = chainLane < 0 ? "none" : LANES[chainLane];
                    add(m, "chainShots." + key, 1);
                    add(m, "chainValue." + key, q);
                    if (assistLane >= 0) add(m, "assistValue." + LANES[assistLane], q);
                    if (chainCross) add(m, "crossShotValue", q);
                    chainLane = -1;
                    assistLane = -1;
                    chainCross = false;
                }
            }
        }

        // How often a wide option is offered to the side's carrier, and how likely it is chosen when offered.
        String prefix = t.name() + "-";
        for (RoundResult r : match.rounds()) {
            for (PrivateAudit.DecisionTrace d : r.privateAudit().decisions()) {
                if (!d.actorId().startsWith(prefix)) continue;
                add(m, "decisions", 1);
                for (String kind : WIDE_OPTIONS) {
                    double best = -1;
                    boolean chosen = false;
                    for (int i = 0; i < d.options().size(); i++) {
                        PrivateAudit.OptionScore s = d.options().get(i);
                        if (!s.label().equals(kind) && !s.label().startsWith(kind + "->")) continue;
                        best = Math.max(best, s.choiceProbability());
                        if (i == d.chosenIndex()) chosen = true;
                    }
                    if (best >= 0) {
                        add(m, "offered." + kind, 1);
                        add(m, "offeredProb." + kind, best);
                        add(m, "chosen." + kind, chosen ? 1 : 0);
                    }
                }
            }
        }
        return m;
    }

    private static double num(Object o) {
        return o instanceof Number n ? n.doubleValue() : 0;
    }

    private static void put(Map<String, Double> m, String k, double v) {
        m.put(k, v);
    }

    private static void add(Map<String, Double> m, String k, double v) {
        m.merge(k, v, Double::sum);
    }
}
