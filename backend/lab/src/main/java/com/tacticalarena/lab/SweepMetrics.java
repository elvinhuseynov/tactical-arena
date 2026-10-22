package com.tacticalarena.lab;

import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.ReplayFrame;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.pitch.Pitch;
import com.tacticalarena.engine.policy.MatchRunner.PlayedMatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * TA-019: observable consequences for side A in one game, measured from public outputs only.
 * Lengths are metres; shares are 0..1.
 */
public record SweepMetrics(
        double blockHeightM,
        double lineDepthDefendingM,
        double spreadOutOfPossessionM,
        double passLengthM,
        double throughBalls,
        double leftLaneShare,
        double forwardAfterRegainM,
        double energyAtFullTime,
        double offsides,
        double opponentStrikerSpaceM) {

    public static final List<String> NAMES = List.of("blockHeightM", "lineDepthDefendingM", "spreadOutOfPossessionM",
            "passLengthM", "throughBalls", "leftLaneShare", "forwardAfterRegainM", "energyAtFullTime", "offsides",
            "opponentStrikerSpaceM");

    public double get(int i) {
        return switch (i) {
            case 0 -> blockHeightM;
            case 1 -> lineDepthDefendingM;
            case 2 -> spreadOutOfPossessionM;
            case 3 -> passLengthM;
            case 4 -> throughBalls;
            case 5 -> leftLaneShare;
            case 6 -> forwardAfterRegainM;
            case 7 -> energyAtFullTime;
            case 8 -> offsides;
            case 9 -> opponentStrikerSpaceM;
            default -> throw new IndexOutOfBoundsException(i);
        };
    }

    public static SweepMetrics of(PlayedMatch match, TeamId a) {
        List<PlayerState> players = match.finalState().players();
        Set<String> outfieldA = new HashSet<>();
        Set<String> outfieldB = new HashSet<>();
        String opponentStriker = null;
        for (PlayerState p : players) {
            if (p.isGoalkeeper()) continue;
            (p.teamId() == a ? outfieldA : outfieldB).add(p.id());
            if (p.teamId() != a && p.position() == Position.ST && opponentStriker == null) opponentStriker = p.id();
        }
        double block = 0;
        double line = 0;
        double spread = 0;
        double strikerSpace = 0;
        int frames = 0;
        int defending = 0;
        for (RoundResult r : match.rounds()) {
            for (ReplayFrame f : r.replay()) {
                List<Double> xs = new ArrayList<>();
                List<Double> ys = new ArrayList<>();
                List<double[]> aPos = new ArrayList<>();
                double[] striker = null;
                for (ReplayFrame.PlayerPosition p : f.players()) {
                    if (outfieldA.contains(p.id())) {
                        xs.add(Pitch.rel(a, p.x()));
                        ys.add((double) p.y());
                        aPos.add(new double[]{p.x(), p.y()});
                    }
                    if (p.id().equals(opponentStriker)) striker = new double[]{p.x(), p.y()};
                }
                block += xs.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
                frames++;
                if (striker != null) {
                    double min = Double.MAX_VALUE;
                    for (double[] q : aPos) min = Math.min(min, Pitch.meters(q[0], q[1], striker[0], striker[1]));
                    strikerSpace += min;
                }
                if (f.possessionTeamId() != a) {
                    List<Double> sorted = new ArrayList<>(xs);
                    sorted.sort(null);
                    line += sorted.get(0);
                    double mean = ys.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
                    spread += Math.sqrt(ys.stream().mapToDouble(y -> (y - mean) * (y - mean)).average().orElseThrow());
                    defending++;
                }
            }
        }
        double passLen = 0;
        int passes = 0;
        int through = 0;
        int attackingPasses = 0;
        int left = 0;
        int offsides = 0;
        double forward = 0;
        int afterRegain = 0;
        for (RoundResult r : match.rounds()) {
            int regainedAt = Integer.MIN_VALUE;
            for (MatchEvent e : r.events()) {
                if (e.teamId() != a) continue;
                if (e.type() == EventType.INTERCEPTION || e.type() == EventType.TURNOVER) regainedAt = e.second();
                if (e.type() != EventType.PASS) continue;
                Map<String, Object> ev = e.evidence();
                if ("THROUGH".equals(ev.get("passType"))) through++;
                if (Boolean.TRUE.equals(ev.get("offside"))) offsides++;
                if (!"CLEARANCE".equals(ev.get("passType"))) {
                    passLen += ((Number) ev.get("lengthMeters")).doubleValue();
                    passes++;
                }
                if (e.second() - regainedAt <= 12) {
                    forward += ((Number) ev.get("forwardMeters")).doubleValue();
                    afterRegain++;
                }
                if (Boolean.TRUE.equals(ev.get("completed")) && e.to() != null && Pitch.rel(a, e.to().x()) > 5000) {
                    attackingPasses++;
                    if (Pitch.rel(a, e.to().y()) < 4000) left++;
                }
            }
        }
        Map<String, Integer> energy = new HashMap<>();
        for (PlayerState p : players) if (outfieldA.contains(p.id())) energy.put(p.id(), p.energy());
        double m = Pitch.LENGTH_M / Pitch.SIZE;
        return new SweepMetrics(block / frames * m, defending == 0 ? Double.NaN : line / defending * m,
                defending == 0 ? Double.NaN : spread / defending * Pitch.WIDTH_M / Pitch.SIZE,
                passes == 0 ? Double.NaN : passLen / passes, through,
                attackingPasses == 0 ? Double.NaN : left / (double) attackingPasses,
                afterRegain == 0 ? Double.NaN : forward / afterRegain,
                energy.values().stream().mapToInt(Integer::intValue).average().orElseThrow() / 100.0, offsides,
                frames == 0 ? Double.NaN : strikerSpace / frames);
    }
}
