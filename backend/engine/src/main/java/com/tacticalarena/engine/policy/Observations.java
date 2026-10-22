package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.OutfieldAttributes;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.PublicMatchView.PublicPlayer;
import com.tacticalarena.engine.model.ReplayFrame;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.pitch.Pitch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Evidence a human could gather by watching earlier rounds. Everything here reads public data only. */
public final class Observations {
    private Observations() {
    }

    private static Set<String> ids(PolicyContext ctx, TeamId team) {
        Set<String> ids = new HashSet<>();
        for (PublicPlayer p : ctx.view().players()) {
            if (p.teamId() == team) ids.add(p.id());
        }
        return ids;
    }

    private static List<MatchEvent> events(List<RoundObservation> rounds, TeamId team, EventType type) {
        List<MatchEvent> out = new ArrayList<>();
        for (RoundObservation r : rounds) {
            for (MatchEvent e : r.events()) {
                if (e.teamId() == team && e.type() == type) out.add(e);
            }
        }
        return out;
    }

    private static double number(MatchEvent e, String key) {
        return ((Number) e.evidence().get(key)).doubleValue();
    }

    /** Opponent's second-last defender, in metres from their own goal, while we had the ball. NaN if unseen. */
    public static double opponentLineDepthM(PolicyContext ctx, int rounds) {
        TeamId opp = ctx.opponent();
        Set<String> oppIds = ids(ctx, opp);
        double sum = 0;
        int n = 0;
        for (RoundObservation r : ctx.recent(rounds)) {
            for (ReplayFrame f : r.replay()) {
                if (f.possessionTeamId() != ctx.team()) continue;
                List<Double> xs = new ArrayList<>();
                for (ReplayFrame.PlayerPosition p : f.players()) {
                    if (oppIds.contains(p.id())) xs.add(Pitch.rel(opp, p.x()));
                }
                xs.sort(Comparator.naturalOrder());
                sum += xs.get(1) * Pitch.LENGTH_M / Pitch.SIZE;
                n++;
            }
        }
        return n == 0 ? Double.NaN : sum / n;
    }

    /** Mean pressure our passers were under. NaN if we made no passes. */
    public static double pressureOnOurPasses(PolicyContext ctx, int rounds) {
        return events(ctx.recent(rounds), ctx.team(), EventType.PASS).stream()
                .mapToDouble(e -> number(e, "passerPressure")).average().orElse(Double.NaN);
    }

    /** Mean length of the opponent's passes, excluding clearances. NaN if unseen. */
    public static double opponentPassLengthM(PolicyContext ctx, int rounds) {
        return events(ctx.recent(rounds), ctx.opponent(), EventType.PASS).stream()
                .filter(e -> !"CLEARANCE".equals(e.evidence().get("passType")))
                .mapToDouble(e -> number(e, "lengthMeters")).average().orElse(Double.NaN);
    }

    /**
     * Where the opponent attacks, in THEIR frame: shares of {left, centre, right} over their completed passes
     * into our half and their shots. All zeros if unseen.
     */
    public static double[] opponentAttackLanes(PolicyContext ctx, int rounds) {
        TeamId opp = ctx.opponent();
        double[] counts = new double[3];
        List<MatchEvent> actions = new ArrayList<>();
        events(ctx.recent(rounds), opp, EventType.PASS).stream()
                .filter(e -> Boolean.TRUE.equals(e.evidence().get("completed")) && e.to() != null
                        && Pitch.rel(opp, e.to().x()) > Pitch.SIZE / 2.0)
                .forEach(actions::add);
        actions.addAll(events(ctx.recent(rounds), opp, EventType.SHOT));
        for (MatchEvent e : actions) {
            double relY = Pitch.rel(opp, e.type() == EventType.SHOT ? e.from().y() : e.to().y());
            counts[relY < 4000 ? 0 : relY <= 6000 ? 1 : 2]++;
        }
        double total = counts[0] + counts[1] + counts[2];
        if (total > 0) for (int i = 0; i < 3; i++) counts[i] /= total;
        return counts;
    }

    /** The opponent player involved in the largest share of their shots and final-third receptions. */
    public static Optional<String> opponentMainThreat(PolicyContext ctx, int rounds, double minShare) {
        TeamId opp = ctx.opponent();
        Map<String, Integer> involvement = new HashMap<>();
        for (MatchEvent e : events(ctx.recent(rounds), opp, EventType.SHOT)) involvement.merge(e.actorId(), 2, Integer::sum);
        for (MatchEvent e : events(ctx.recent(rounds), opp, EventType.PASS)) {
            if (Boolean.TRUE.equals(e.evidence().get("completed")) && e.targetId() != null && e.to() != null
                    && Pitch.rel(opp, e.to().x()) >= 7400) {
                involvement.merge(e.targetId(), 1, Integer::sum);
            }
        }
        int total = involvement.values().stream().mapToInt(Integer::intValue).sum();
        if (total < 5) return Optional.empty();
        // Sorted iteration keeps tie-breaking deterministic.
        return involvement.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .filter(en -> en.getValue() >= minShare * total)
                .map(Map.Entry::getKey).findFirst();
    }

    /** The slowest opponent defender by public pace rating. */
    public static Optional<String> slowestOpponentDefender(PolicyContext ctx) {
        return ctx.view().players().stream()
                .filter(p -> p.teamId() == ctx.opponent() && (p.position() == Position.CB || p.position() == Position.FB))
                .min(Comparator.comparingInt((PublicPlayer p) -> ((OutfieldAttributes) p.attributes()).pace())
                        .thenComparing(PublicPlayer::id))
                .map(PublicPlayer::id);
    }
}
