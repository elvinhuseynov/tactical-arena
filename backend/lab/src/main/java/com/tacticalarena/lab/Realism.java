package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.ReplayFrame;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.RoundSummary;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.pitch.Pitch;
import com.tacticalarena.engine.sim.RoundSimulator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;

/**
 * Match-statistics realism on mirrored default plans: volumes, set pieces, where goals come from and who shoots.
 * The reference ranges are rough real-football orientation values, not calibration targets.
 */
final class Realism {
    private Realism() {
    }

    private static final class Tally {
        final Map<String, Double> perMatch = new TreeMap<>();
        final Map<String, Integer> goalOrigin = new TreeMap<>();
        final Map<String, Integer> shooters = new TreeMap<>();
        int matches;
        int goals;
        int shots;

        void add(String key, double v) {
            perMatch.merge(key, v, Double::sum);
        }

        void merge(Tally o) {
            o.perMatch.forEach(this::add);
            o.goalOrigin.forEach((k, v) -> goalOrigin.merge(k, v, Integer::sum));
            o.shooters.forEach((k, v) -> shooters.merge(k, v, Integer::sum));
            matches += o.matches;
            goals += o.goals;
            shots += o.shots;
        }
    }

    private static Tally play(Archetype squad, long seed, EngineBalanceConfig config) {
        Tally t = new Tally();
        MatchState state = Squads.createFixture(new FixtureOptions(squad, squad, FormationId.F_4_3_3, FormationId.F_4_3_3, seed));
        Map<String, String> positions = new HashMap<>();
        for (PlayerState p : state.players()) positions.put(p.id(), p.position().name());
        double cq = 0;
        double distance = 0;
        for (int r = 0; r < MatchState.ROUNDS; r++) {
            RoundResult result = RoundSimulator.simulateRound(state, Map.of(), config);
            RoundSummary s = result.publicSummary();
            t.add("passes", s.passesAttempted().blue() + s.passesAttempted().red());
            t.add("passes completed", s.passesCompleted().blue() + s.passesCompleted().red());
            t.add("corners", s.corners().blue() + s.corners().red());
            t.add("fouls", s.foulsCommitted().blue() + s.foulsCommitted().red());
            Map<TeamId, String> origin = new EnumMap<>(TeamId.class);
            Map<String, MatchEvent> byId = new HashMap<>();
            for (MatchEvent e : result.events()) {
                byId.put(e.id(), e);
                switch (e.type()) {
                    case INTERCEPTION, TURNOVER -> {
                        t.add("possession changes", 1);
                        origin.put(e.teamId(), "open play: ball won in opponent's " + e.evidence().get("lostBand"));
                    }
                    case RESTART -> {
                        String restart = String.valueOf(e.evidence().get("restart"));
                        origin.put(e.teamId(), "open play after " + restart);
                        if (restart.equals("PENALTY")) t.add("penalties", 1);
                        if (restart.equals("FREE_KICK")) t.add("free kicks", 1);
                    }
                    case DRIBBLE -> t.add("carries", 1);
                    case PASS -> {
                        if (Boolean.TRUE.equals(e.evidence().get("offside"))) t.add("offsides", 1);
                        Object type = e.evidence().get("passType");
                        boolean done = Boolean.TRUE.equals(e.evidence().get("completed"));
                        if (e.evidence().get("setPiece") == null) {
                            t.add("passes " + type, 1);
                            if (done) t.add("completed " + type, 1);
                        }
                        if ("CROSS".equals(type) && e.evidence().get("setPiece") == null) {
                            t.add("open-play crosses", 1);
                            if (done) t.add("crosses won", 1);
                        }
                        if ("CUTBACK".equals(type)) {
                            t.add("cut-backs", 1);
                            if (done) t.add("cut-backs completed", 1);
                        }
                    }
                    case SHOT -> {
                        t.shots++;
                        cq += ((Number) e.evidence().get("chanceQuality")).doubleValue();
                        distance += ((Number) e.evidence().get("distanceMeters")).doubleValue();
                        t.shooters.merge(positions.get(e.actorId()), 1, Integer::sum);
                        if (e.evidence().get("setPiece") == null) {
                            t.add("open-play shots", 1);
                            if (Boolean.TRUE.equals(e.evidence().get("header"))) {
                                t.add("open-play headers", 1);
                                t.add("open-play header quality", ((Number) e.evidence().get("chanceQuality")).doubleValue());
                            }
                        }
                    }
                    case GOAL -> {
                        t.goals++;
                        Object setPiece = byId.get(e.causeEventId()).evidence().get("setPiece");
                        t.goalOrigin.merge(setPiece != null ? "set piece: " + setPiece
                                : origin.getOrDefault(e.teamId(), "open play: carried over"), 1, Integer::sum);
                    }
                    default -> {
                    }
                }
            }
            restartLaws(t, result, s.toSecond());
            spacing(t, result, byId);
            state = result.nextState();
        }
        t.add("chance quality", cq);
        t.add("shot distance", distance);
        t.matches = 1;
        return t;
    }

    /**
     * D-077 restart laws, read from the replay keyframe recorded when each restart is taken: the nearest opponent at
     * free kicks and corners, encroachments (inside 9.15 m, or 2 m at throw-ins), attackers in the box at goal kicks.
     * Goal kicks whose wait was cut short by the end of a round are skipped: they are not carried over (D-084).
     */
    private static void restartLaws(Tally t, RoundResult result, int roundEnd) {
        for (MatchEvent e : result.events()) {
            if (e.type() != EventType.RESTART) continue;
            String kind = String.valueOf(e.evidence().get("restart"));
            ReplayFrame taken = takenFrame(result, e.id());
            if (taken == null) continue;
            if (kind.equals("GOAL_KICK")) {
                if (taken.second() >= roundEnd) continue;
                t.add("goal kicks", 1);
                for (ReplayFrame.PlayerPosition p : taken.players()) {
                    if (p.id().startsWith(e.teamId().name())) continue;
                    double rx = Pitch.rel(e.teamId(), p.x());
                    if (rx < Pitch.unitsX(16.5) && Math.abs(Pitch.rel(e.teamId(), p.y()) - 5000) <= 20.16 / Pitch.WIDTH_M * Pitch.SIZE) {
                        t.add("attackers in box at goal kicks", 1);
                    }
                }
                continue;
            }
            double required = kind.equals("THROW_IN") ? 2.0 : kind.equals("FREE_KICK") || kind.equals("CORNER") ? 9.15 : -1;
            if (required < 0) continue;
            double nearest = Double.MAX_VALUE;
            for (ReplayFrame.PlayerPosition p : taken.players()) {
                if (!p.id().startsWith(e.teamId().name())) nearest = Math.min(nearest, Pitch.meters(p.x(), p.y(), e.from().x(), e.from().y()));
            }
            t.add("restarts checked", 1);
            if (nearest < required - 0.5) t.add("encroachments", 1);
            if (required > 2) {
                t.add("set-piece restarts", 1);
                t.add("nearest opponent at set pieces", nearest);
            }
        }
    }

    /**
     * D-080 spacing, read from the keyframe after each completed open-play pass or carry: two outfield teammates within
     * 1.5 m of each other, three or more defenders within 4 m of the ball, and an attacker and a defender within 1 m
     * of each other more than 5 m from the ball (a defender standing on his man instead of goal-side of him).
     */
    private static void spacing(Tally t, RoundResult result, Map<String, MatchEvent> byId) {
        for (ReplayFrame f : result.replay()) {
            MatchEvent e = byId.get(f.eventId());
            if (e == null || f.possessionTeamId() == null || !Boolean.TRUE.equals(e.evidence().get("completed"))) continue;
            if (e.type() != EventType.PASS && e.type() != EventType.DRIBBLE) continue;
            t.add("spacing frames", 1);
            List<ReplayFrame.PlayerPosition> outfield = f.players().stream()
                    .filter(p -> !p.id().endsWith("-1")).toList();
            boolean teammates = false;
            boolean overlap = false;
            int nearBall = 0;
            for (int i = 0; i < outfield.size(); i++) {
                ReplayFrame.PlayerPosition a = outfield.get(i);
                boolean aAttacks = a.id().startsWith(f.possessionTeamId().name());
                if (!aAttacks && Pitch.meters(a.x(), a.y(), f.ball().x(), f.ball().y()) < 4) nearBall++;
                for (int j = i + 1; j < outfield.size(); j++) {
                    ReplayFrame.PlayerPosition b = outfield.get(j);
                    double d = Pitch.meters(a.x(), a.y(), b.x(), b.y());
                    boolean same = aAttacks == b.id().startsWith(f.possessionTeamId().name());
                    if (same && d < 1.5) teammates = true;
                    if (!same && d < 1.0 && Pitch.meters(a.x(), a.y(), f.ball().x(), f.ball().y()) > 5) overlap = true;
                }
            }
            if (teammates) t.add("teammate clump frames", 1);
            if (nearBall >= 3) t.add("press pile frames", 1);
            if (overlap) t.add("overlap frames", 1);
        }
    }

    /** Last keyframe of a restart, including frames re-tagged by players tiring during its wait (FATIGUE events). */
    private static ReplayFrame takenFrame(RoundResult result, String eventId) {
        java.util.Set<String> fatigue = new java.util.HashSet<>();
        for (MatchEvent e : result.events()) if (e.type() == EventType.FATIGUE) fatigue.add(e.id());
        ReplayFrame found = null;
        for (ReplayFrame f : result.replay()) {
            if (f.eventId().equals(eventId)) found = f;
            else if (found != null && fatigue.contains(f.eventId())) found = f;
            else if (found != null) break;
        }
        return found;
    }

    /** Goals, shots and pass completion per match over {@code matchesPerSquad} mirrored matches per squad. */
    static double[] quick(int matchesPerSquad, long seed, EngineBalanceConfig config) {
        Tally all = new Tally();
        for (Archetype squad : Archetype.values()) {
            IntStream.range(0, matchesPerSquad).parallel().mapToObj(i -> play(squad, (seed + i) & 0xFFFFFFFFL, config))
                    .toList().forEach(all::merge);
        }
        double n = all.matches;
        return new double[]{all.goals / n, all.shots / n, all.perMatch.get("passes completed") / all.perMatch.get("passes")};
    }

    private static String completion(Map<String, Double> m, String type) {
        return String.format(Locale.ROOT, "%.0f%%", 100 * m.getOrDefault("completed " + type, 0.0) / Math.max(1, m.getOrDefault("passes " + type, 0.0)));
    }

    private static String share(Map<String, Double> m, String key) {
        return String.format(Locale.ROOT, "%.1f%%", 100 * m.getOrDefault(key, 0.0) / m.getOrDefault("spacing frames", 1.0));
    }

    static void run(Path dir, String header, int matchesPerSquad, long seed, EngineBalanceConfig config) throws IOException {
        Tally all = new Tally();
        for (Archetype squad : Archetype.values()) {
            List<Tally> games = IntStream.range(0, matchesPerSquad).parallel()
                    .mapToObj(i -> play(squad, (seed + i) & 0xFFFFFFFFL, config)).toList();
            games.forEach(all::merge);
        }
        double n = all.matches;
        Map<String, Double> m = all.perMatch;
        String[][] rows = {
                {"Goals", String.format(Locale.ROOT, "%.2f", all.goals / n), "2.5–2.9"},
                {"Shots", String.format(Locale.ROOT, "%.1f", all.shots / n), "22–28"},
                {"Chance quality per shot", String.format(Locale.ROOT, "%.3f", m.get("chance quality") / all.shots), "≈ 0.10 (xG/shot)"},
                {"Average shot distance (m)", String.format(Locale.ROOT, "%.1f", m.get("shot distance") / all.shots), "16–18"},
                {"Passes", String.format(Locale.ROOT, "%.0f", m.get("passes") / n), "850–1000"},
                {"Pass completion", String.format(Locale.ROOT, "%.1f%%", 100 * m.get("passes completed") / m.get("passes")), "78–85%"},
                {"Carries (engine steps)", String.format(Locale.ROOT, "%.0f", m.get("carries") / n), "—"},
                {"Possession changes", String.format(Locale.ROOT, "%.0f", m.get("possession changes") / n), "≈ 200–300"},
                {"Offsides", String.format(Locale.ROOT, "%.2f", m.getOrDefault("offsides", 0.0) / n), "3–5"},
                {"Corners", String.format(Locale.ROOT, "%.1f", m.get("corners") / n), "9–11"},
                {"Fouls", String.format(Locale.ROOT, "%.1f", m.get("fouls") / n), "20–25"},
                {"Penalties", String.format(Locale.ROOT, "%.2f", m.getOrDefault("penalties", 0.0) / n), "0.25–0.35"},
                {"Nearest opponent when a free kick or corner is taken (m)", String.format(Locale.ROOT, "%.1f",
                        m.getOrDefault("nearest opponent at set pieces", 0.0) / m.getOrDefault("set-piece restarts", 1.0)), "≥ 9.15 (law)"},
                {"Encroachments at free kicks, corners, throw-ins", String.format(Locale.ROOT, "%.0f of %.0f",
                        m.getOrDefault("encroachments", 0.0), m.getOrDefault("restarts checked", 0.0)), "0 (law)"},
                {"Attackers in the box when a goal kick is taken", String.format(Locale.ROOT, "%.0f in %.0f goal kicks",
                        m.getOrDefault("attackers in box at goal kicks", 0.0), m.getOrDefault("goal kicks", 0.0)), "0 (law)"},
                {"Open-play crosses (share won in the air)", String.format(Locale.ROOT, "%.1f (%.0f%%)", m.getOrDefault("open-play crosses", 0.0) / n,
                        100 * m.getOrDefault("crosses won", 0.0) / Math.max(1, m.getOrDefault("open-play crosses", 0.0))), "≈ 30–40 (≈ 20–25%)"},
                {"Completion short / forward / long / switch / through", String.format(Locale.ROOT, "%s / %s / %s / %s / %s",
                        completion(m, "SHORT"), completion(m, "PROGRESSIVE"), completion(m, "LONG"), completion(m, "SWITCH"), completion(m, "THROUGH")),
                        "≈ 90 / 75 / 55 / 60 / 40%"},
                {"Cut-backs (completed)", String.format(Locale.ROOT, "%.1f (%.0f%%)", m.getOrDefault("cut-backs", 0.0) / n,
                        100 * m.getOrDefault("cut-backs completed", 0.0) / Math.max(1, m.getOrDefault("cut-backs", 0.0))), "—"},
                {"Headers among open-play shots (mean chance quality)", String.format(Locale.ROOT, "%.1f%% (%.3f)", 100 * m.getOrDefault("open-play headers", 0.0)
                        / Math.max(1, m.getOrDefault("open-play shots", 0.0)), m.getOrDefault("open-play header quality", 0.0)
                        / Math.max(1, m.getOrDefault("open-play headers", 0.0))), "≈ 15–25% (≈ 0.10)"},
                {"Open-play frames with two teammates within 1.5 m", share(m, "teammate clump frames"), "rare"},
                {"Open-play frames with 3+ defenders within 4 m of the ball", share(m, "press pile frames"), "rare"},
                {"Open-play frames with a defender on top of an attacker away from the ball (< 1 m)", share(m, "overlap frames"), "rare"},
        };
        StringBuilder md = new StringBuilder("# Suite `realism`\n\n").append(header)
                .append(String.format(Locale.ROOT, "\n\n%d mirrored PASSIVE matches (%d per squad, 4-3-3). Reference ranges are rough"
                        + " real-football orientation values, not calibration targets.\n\n| Per match | Engine | Real football (rough) |\n|---|---:|---|\n",
                        all.matches, matchesPerSquad));
        for (String[] r : rows) md.append("| ").append(r[0]).append(" | ").append(r[1]).append(" | ").append(r[2]).append(" |\n");
        md.append("\n## Where goals come from\n\nReal football (rough): set pieces incl. penalties ≈ 25–35%; goals from possessions won near the"
                + " opponent's goal ≈ 20–30%.\n\n| Origin | Share |\n|---|---:|\n");
        all.goalOrigin.forEach((k, v) -> md.append(String.format(Locale.ROOT, "| %s | %.1f%% |\n", k, 100.0 * v / all.goals)));
        md.append("\n## Who shoots\n\n| Position | Share of shots |\n|---|---:|\n");
        all.shooters.forEach((k, v) -> md.append(String.format(Locale.ROOT, "| %s | %.1f%% |\n", k, 100.0 * v / all.shots)));
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("summary.md"), md.toString(), StandardCharsets.UTF_8);
    }
}
