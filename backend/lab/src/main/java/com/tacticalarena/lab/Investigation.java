package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.ReplayFrame;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics.AfterRegain;
import com.tacticalarena.engine.model.TeamTactics.AttackFocus;
import com.tacticalarena.engine.model.TeamTactics.BuildUp;
import com.tacticalarena.engine.model.TeamTactics.DefensivePosture;
import com.tacticalarena.engine.model.TeamTactics.DefensiveWidth;
import com.tacticalarena.engine.pitch.Pitch;
import com.tacticalarena.engine.policy.MatchRunner.PlayedMatch;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Investigations before any balance change (owner, 2026-10-30). All use fixed plans, never bots:
 * <ul>
 *   <li>{@code answers}: every one of the 216 plans against one target plan, screened on few pairs, the best re-tested
 *   on many pairs on independent (holdout) seeds; repeated per squad and formation profile;</li>
 *   <li>{@code regain-h2h}: COUNTER vs SECURE with every other order identical, in all 108 configurations;</li>
 *   <li>{@code transitions}: every ball lost, by the loser's and winner's after-regain order and whether the loser was in
 *   its regain window: players goal-side of the ball, recovery time, and the winner's next 30 s.</li>
 * </ul>
 */
final class Investigation {
    private Investigation() {
    }

    static final String TARGET = "DIRECT,MID,BALANCED,BALANCED,COUNTER";
    private static final int CONFIRM_TOP = 8;
    private static final int WINDOW_AFTER_LOSS = 30;
    private static final int RECOVERED_GOAL_SIDE = 8;

    record Profile(String label, Archetype squad, FormationId formation) {
    }

    static final List<Profile> PROFILES = List.of(
            new Profile("Balanced squads, 4-3-3", Archetype.BALANCED, FormationId.F_4_3_3),
            new Profile("Possession squads, 4-3-3", Archetype.POSSESSION, FormationId.F_4_3_3),
            new Profile("Counter squads, 4-3-3", Archetype.COUNTER, FormationId.F_4_3_3),
            new Profile("Balanced squads, 4-4-2", Archetype.BALANCED, FormationId.F_4_4_2),
            new Profile("Balanced squads, 4-2-3-1", Archetype.BALANCED, FormationId.F_4_2_3_1));

    /** All 3 × 3 × 4 × 3 × 2 = 216 static plans. */
    static List<String> allPlans() {
        List<String> plans = new ArrayList<>();
        for (BuildUp b : BuildUp.values())
            for (DefensivePosture p : DefensivePosture.values())
                for (AttackFocus f : AttackFocus.values())
                    for (DefensiveWidth w : DefensiveWidth.values())
                        for (AfterRegain r : AfterRegain.values()) plans.add(b + "," + p + "," + f + "," + w + "," + r);
        return plans;
    }

    static Estimate share(String a, String b, Profile p, int pairs, long seed, EngineBalanceConfig config) {
        Matchup m = Matchup.of("STATIC:" + a, p.squad(), p.formation(), "STATIC:" + b, p.squad(), p.formation());
        List<GameRow> rows = PairedRunner.run("investigate", m, pairs, seed, config, (match, side) -> null)
                .stream().map(PairedRunner.Game::row).toList();
        return MatchupSummary.of(m, rows).pointsShareA();
    }

    // ---------------------------------------------------------------- answers

    static void answers(Path dir, String header, int screenPairs, int confirmPairs, long seed, long holdoutSeed,
                        EngineBalanceConfig config) throws IOException {
        List<String> plans = allPlans().stream().filter(p -> !p.equals(TARGET)).toList();
        StringBuilder md = new StringBuilder("# Suite `answers`\n\n").append(header).append(String.format(Locale.ROOT,
                "\n\nTarget `%s` (%s). Each of the other %d plans plays it with sides swapped: screened on %d pairs (tuning seeds), "
                        + "then the %d best re-tested on %d pairs on holdout seeds (base %d). Shares are the **challenger's** points share; "
                        + "an answer holds the target to ≤ 0.45, so the challenger needs ≥ 0.55.\n\n",
                PayoffMatrix.shortName(TARGET), TARGET, plans.size(), screenPairs, CONFIRM_TOP, confirmPairs, holdoutSeed));
        StringBuilder overview = new StringBuilder("## Overview\n\n| Profile | Challengers ≥ 0.55 in screen | Best confirmed answer | Its share (holdout) | Target holds |\n|---|---:|---|---|---|\n");
        StringBuilder detail = new StringBuilder();
        StringBuilder json = new StringBuilder("{\"target\": \"" + TARGET + "\", \"profiles\": [");
        for (int pi = 0; pi < PROFILES.size(); pi++) {
            Profile p = PROFILES.get(pi);
            double[] screen = new double[plans.size()];
            IntStream.range(0, plans.size()).parallel().forEach(i -> screen[i] = share(plans.get(i), TARGET, p, screenPairs, seed, config).mean());
            Integer[] order = IntStream.range(0, plans.size()).boxed().toArray(Integer[]::new);
            java.util.Arrays.sort(order, Comparator.comparingDouble(i -> -screen[i]));
            Estimate[] confirmed = new Estimate[CONFIRM_TOP];
            IntStream.range(0, CONFIRM_TOP).parallel().forEach(k -> confirmed[k] = share(plans.get(order[k]), TARGET, p, confirmPairs, holdoutSeed, config));
            int best = 0;
            for (int k = 1; k < CONFIRM_TOP; k++) if (confirmed[k].mean() > confirmed[best].mean()) best = k;
            long answers = IntStream.range(0, plans.size()).filter(i -> screen[i] >= 0.55).count();
            Estimate b = confirmed[best];
            String verdict = b.low() >= 0.55 ? "no: a clear answer exists" : b.mean() >= 0.55 ? "borderline: answer ≥ 0.55 but CI includes 0.55"
                    : b.mean() > 0.5 ? "partly: best answer wins but < 0.55" : "yes: nothing beats it";
            overview.append(String.format(Locale.ROOT, "| %s | %d of %d | `%s` | %s | %s |\n", p.label(), answers, plans.size(),
                    PayoffMatrix.shortName(plans.get(order[best])), b.format(3), verdict));
            detail.append("## ").append(p.label()).append("\n\n| Rank | Challenger | Plan | Screen | Confirmed (holdout) |\n|---:|---|---|---:|---|\n");
            for (int k = 0; k < 15; k++) {
                String plan = plans.get(order[k]);
                detail.append(String.format(Locale.ROOT, "| %d | `%s` | %s | %.3f | %s |\n", k + 1, PayoffMatrix.shortName(plan), plan,
                        screen[order[k]], k < CONFIRM_TOP ? confirmed[k].format(3) : ""));
            }
            detail.append(String.format(Locale.ROOT, "\nWorst 5 challengers in the screen: %s\n\n", IntStream.range(plans.size() - 5, plans.size())
                    .mapToObj(k -> String.format(Locale.ROOT, "`%s` %.3f", PayoffMatrix.shortName(plans.get(order[k])), screen[order[k]]))
                    .reduce((x, y) -> x + ", " + y).orElse("")));
            json.append(pi == 0 ? "" : ",").append("{\"label\": \"").append(p.label()).append("\", \"screen\": {");
            for (int i = 0; i < plans.size(); i++) json.append(i == 0 ? "" : ",").append(String.format(Locale.ROOT, "\"%s\": %.4f", PayoffMatrix.shortName(plans.get(i)), screen[i]));
            json.append("}, \"confirmed\": [");
            for (int k = 0; k < CONFIRM_TOP; k++) json.append(k == 0 ? "" : ",").append(String.format(Locale.ROOT, "{\"plan\": \"%s\", \"share\": %s}",
                    PayoffMatrix.shortName(plans.get(order[k])), confirmed[k].json()));
            json.append("]}");
            System.out.printf(Locale.ROOT, "answers %-26s best %s %s%n", p.label(), PayoffMatrix.shortName(plans.get(order[best])), b.format(3));
        }
        json.append("]}");
        write(dir, md.append(overview).append('\n').append(detail), json);
    }

    // ---------------------------------------------------------------- regain-h2h

    static void regainHeadToHead(Path dir, String header, int pairs, long seed, EngineBalanceConfig config) throws IOException {
        Profile p = PROFILES.get(0);
        List<String> bases = allPlans().stream().filter(s -> s.endsWith(",COUNTER")).map(s -> s.substring(0, s.lastIndexOf(','))).toList();
        Estimate[] e = new Estimate[bases.size()];
        IntStream.range(0, bases.size()).parallel().forEach(i -> e[i] = share(bases.get(i) + ",COUNTER", bases.get(i) + ",SECURE", p, pairs, seed, config));
        StringBuilder md = new StringBuilder("# Suite `regain-h2h`\n\n").append(header).append(String.format(Locale.ROOT,
                "\n\nCOUNTER vs SECURE with every other order identical, Balanced squads 4-3-3, %d pairs each. Share is COUNTER's points share.\n\n", pairs));
        long above = IntStream.range(0, e.length).filter(i -> e[i].low() > 0.5).count();
        long below = IntStream.range(0, e.length).filter(i -> e[i].high() < 0.5).count();
        double mean = java.util.Arrays.stream(e).mapToDouble(Estimate::mean).average().orElse(Double.NaN);
        md.append(String.format(Locale.ROOT, "COUNTER's mean share %.3f. Significantly better in %d of %d, worse in %d, no clear difference in %d.\n\n",
                mean, above, e.length, below, e.length - above - below));
        String[] names = {"Build-up", "Block", "Attack focus", "Defensive width"};
        md.append("## By order (mean of COUNTER's share over the configurations with that value)\n\n| Order | Value | Mean | Min | Max |\n|---|---|---:|---:|---:|\n");
        StringBuilder json = new StringBuilder("{\"cells\": {");
        for (int c = 0; c < 4; c++) {
            Map<String, List<Double>> by = new LinkedHashMap<>();
            for (int i = 0; i < bases.size(); i++) by.computeIfAbsent(bases.get(i).split(",")[c], k -> new ArrayList<>()).add(e[i].mean());
            for (Map.Entry<String, List<Double>> en : by.entrySet()) {
                var s = en.getValue().stream().mapToDouble(Double::doubleValue).summaryStatistics();
                md.append(String.format(Locale.ROOT, "| %s | %s | %.3f | %.3f | %.3f |\n", names[c], en.getKey(), s.getAverage(), s.getMin(), s.getMax()));
            }
        }
        md.append("\n## Every configuration\n\n| Build-up, block, focus, width | COUNTER share |\n|---|---|\n");
        for (int i = 0; i < bases.size(); i++) {
            md.append("| ").append(bases.get(i)).append(" | ").append(e[i].format(3)).append(e[i].low() > 0.5 ? " **C**" : e[i].high() < 0.5 ? " **S**" : "").append(" |\n");
            json.append(i == 0 ? "" : ",").append("\"").append(bases.get(i)).append("\": ").append(e[i].json());
        }
        json.append("}}");
        write(dir, md, json);
    }

    // ---------------------------------------------------------------- transitions

    /** One ball lost: the loser's state then, and what followed in the next {@link #WINDOW_AFTER_LOSS} seconds. */
    record Loss(String loserOrder, String winnerOrder, boolean inWindow, int goalSide0, int goalSide5, int goalSide10,
                int committedAhead, double committedAheadMeters, int recoverySeconds, boolean regainedFirst,
                int shots, double chanceQuality, int goals, int quarter) {
        boolean lostInOwnHalf() {
            return quarter < 2;
        }
    }

    static List<Loss> trace(PlayedMatch match, Map<TeamId, String> orderOf, double windowSeconds) {
        Map<String, Position> position = new HashMap<>();
        for (PlayerState p : match.finalState().players()) position.put(p.id(), p.position());
        List<Loss> out = new ArrayList<>();
        for (RoundResult r : match.rounds()) {
            Map<TeamId, Integer> lastRegain = new EnumMap<>(TeamId.class);
            List<MatchEvent> events = r.events();
            List<ReplayFrame> frames = r.replay();
            Map<String, Integer> frameOf = new HashMap<>();
            for (int i = 0; i < frames.size(); i++) frameOf.putIfAbsent(frames.get(i).eventId(), i);
            for (int ei = 0; ei < events.size(); ei++) {
                MatchEvent e = events.get(ei);
                boolean change = e.type() == EventType.INTERCEPTION || e.type() == EventType.TURNOVER;
                if (e.type() == EventType.SAVE && Boolean.TRUE.equals(e.evidence().get("held"))) lastRegain.put(e.teamId(), e.second());
                if (!change) continue;
                TeamId winner = e.teamId();
                TeamId loser = winner.opponent();
                Integer since = lastRegain.get(loser);
                boolean inWindow = since != null && e.second() - since <= windowSeconds;
                lastRegain.put(winner, e.second());
                Integer fi = frameOf.get(e.id());
                if (fi == null) continue;
                ReplayFrame at = frames.get(fi);
                int g0 = goalSide(at, loser);
                int g5 = g0;
                int g10 = g0;
                int recovery = g0 >= RECOVERED_GOAL_SIDE ? 0 : -1;
                boolean regained = false;
                for (int k = fi + 1; k < frames.size(); k++) {
                    ReplayFrame f = frames.get(k);
                    if (f.second() > e.second() + WINDOW_AFTER_LOSS) break;
                    if (f.possessionTeamId() == loser) {
                        regained = recovery < 0;
                        break;
                    }
                    int g = goalSide(f, loser);
                    if (f.second() <= e.second() + 5) g5 = g;
                    if (f.second() <= e.second() + 10) g10 = g;
                    if (recovery < 0 && g >= RECOVERED_GOAL_SIDE) recovery = f.second() - e.second();
                }
                int ahead = 0;
                double aheadM = 0;
                double ballRel = Pitch.rel(loser, at.ball().x());
                for (ReplayFrame.PlayerPosition p : at.players()) {
                    Position pos = position.get(p.id());
                    if (!p.id().startsWith(loser.name()) || pos == null) continue;
                    if (pos != Position.FB && pos != Position.CM && pos != Position.DM) continue;
                    double rel = Pitch.rel(loser, p.x());
                    if (rel > ballRel) {
                        ahead++;
                        aheadM += (rel - ballRel) * Pitch.LENGTH_M / Pitch.SIZE;
                    }
                }
                int shots = 0;
                int goals = 0;
                double cq = 0;
                for (int k = ei + 1; k < events.size(); k++) {
                    MatchEvent n = events.get(k);
                    if (n.second() > e.second() + WINDOW_AFTER_LOSS) break;
                    if (n.teamId() != winner) continue;
                    if (n.type() == EventType.SHOT) {
                        shots++;
                        cq += ((Number) n.evidence().get("chanceQuality")).doubleValue();
                    } else if (n.type() == EventType.GOAL) goals++;
                }
                out.add(new Loss(orderOf.get(loser), orderOf.get(winner), inWindow, g0, g5, g10, ahead, ahead == 0 ? 0 : aheadM / ahead,
                        recovery, regained, shots, cq, goals, (int) Math.min(3, Pitch.rel(loser, at.ball().x()) * 4 / Pitch.SIZE)));
            }
        }
        return out;
    }

    /** Outfield players of {@code team} between the ball and their own goal. */
    private static int goalSide(ReplayFrame f, TeamId team) {
        double ballRel = Pitch.rel(team, f.ball().x());
        int n = 0;
        for (ReplayFrame.PlayerPosition p : f.players()) {
            if (!p.id().startsWith(team.name()) || p.id().endsWith("-1")) continue;
            if (Pitch.rel(team, p.x()) < ballRel) n++;
        }
        return n;
    }

    /** Every ball lost in the traced matchups (see {@link #transitions}); {@code matches[0]} receives the match count. */
    static List<Loss> traceAll(int pairs, long seed, EngineBalanceConfig config, int[] matchesOut) {
        double window = config.choice().regainWindowSeconds();
        Profile p = PROFILES.get(0);
        List<Loss> all = new ArrayList<>();
        int matches = 0;
        for (String base : List.of("DIRECT,MID,BALANCED,BALANCED", "MIXED,MID,BALANCED,BALANCED")) {
            for (String[] pair : List.of(new String[]{"COUNTER", "SECURE"}, new String[]{"COUNTER", "COUNTER"}, new String[]{"SECURE", "SECURE"})) {
                Matchup m = Matchup.of("STATIC:" + base + "," + pair[0], p.squad(), p.formation(), "STATIC:" + base + "," + pair[1], p.squad(), p.formation());
                for (PairedRunner.Game<List<Loss>> g : PairedRunner.run("transitions", m, pairs, seed, config, (match, sideOfA) -> {
                    Map<TeamId, String> orderOf = new EnumMap<>(TeamId.class);
                    orderOf.put(sideOfA, pair[0]);
                    orderOf.put(sideOfA.opponent(), pair[1]);
                    return trace(match, orderOf, window);
                })) {
                    all.addAll(g.metrics());
                    matches++;
                }
            }
        }
        matchesOut[0] = matches;
        return all;
    }

    static void transitions(Path dir, String header, int pairs, long seed, EngineBalanceConfig config) throws IOException {
        double window = config.choice().regainWindowSeconds();
        int[] count = new int[1];
        List<Loss> all = traceAll(pairs, seed, config, count);
        int matches = count[0];
        StringBuilder md = new StringBuilder("# Suite `transitions`\n\n").append(header).append(String.format(Locale.ROOT,
                "\n\n%d matches: DIRECT-MID and MIXED-MID plans (balanced focus and width), COUNTER vs SECURE, COUNTER mirror and SECURE mirror, "
                        + "Balanced squads 4-3-3, %d pairs each. Every ball lost (interception or turnover) is classed by the loser's after-regain order, the "
                        + "winner's, and whether the loser had won the ball itself within the last %.0f s (its regain window, so for COUNTER a failed counter). "
                        + "Goal-side = loser's outfield players between the ball and their own goal (of 10). Committed = loser's full-backs and central "
                        + "midfielders ahead of the ball. A loss is exposed when fewer than %d are goal-side; recovery is the time until that many are, unless the loser wins the ball back first. The winner's shots, chance quality (xG) and goals are counted for %d s.\n\n",
                matches, pairs, window, RECOVERED_GOAL_SIDE, WINDOW_AFTER_LOSS));
        md.append("| Loser's order | Winner's order | Loser in regain window | Losses | Per team per match | Goal-side at loss / +5 s / +10 s | Committed ahead (m ahead) | Exposed (< 8 goal-side) · median s to recover · not recovered in 30 s | Winner's shots per 100 losses | xG per 100 | Goals per 100 | Lost in own half | xG per 100, lost in own half / opponent half | Losses by quarter (own goal → theirs) | xG per 100 by quarter |\n")
                .append("|---|---|---|---:|---:|---|---|---|---:|---:|---:|---:|---|---|---|\n");
        StringBuilder json = new StringBuilder("{\"rows\": [");
        boolean first = true;
        for (String lo : List.of("COUNTER", "SECURE")) {
            for (String wo : List.of("SECURE", "COUNTER")) {
                for (boolean w : new boolean[]{true, false}) {
                    List<Loss> s = all.stream().filter(l -> l.loserOrder().equals(lo) && l.winnerOrder().equals(wo) && l.inWindow() == w).toList();
                    if (s.isEmpty()) continue;
                    List<Loss> exposed = s.stream().filter(l -> l.goalSide0() < RECOVERED_GOAL_SIDE).toList();
                    int[] rec = exposed.stream().filter(l -> l.recoverySeconds() >= 0).mapToInt(Loss::recoverySeconds).sorted().toArray();
                    double notRecovered = exposed.isEmpty() ? 0 : exposed.stream().filter(l -> l.recoverySeconds() < 0 && !l.regainedFirst()).count() / (double) exposed.size();
                    double exposedShare = exposed.size() / (double) s.size();
                    double n = s.size();
                    double matchesWithPair = matchesFor(lo, wo, pairs);
                    String row = String.format(Locale.ROOT, "| %s | %s | %s | %d | %.1f | %.1f / %.1f / %.1f | %.2f (%.1f m) | %.0f%% · %s s · %.0f%% | %.1f | %.2f | %.2f | %.0f%% | %.2f / %.2f | %s | %s |\n",
                            lo, wo, w ? "yes" : "no", s.size(), s.size() / matchesWithPair,
                            s.stream().mapToInt(Loss::goalSide0).average().orElse(0), s.stream().mapToInt(Loss::goalSide5).average().orElse(0),
                            s.stream().mapToInt(Loss::goalSide10).average().orElse(0),
                            s.stream().mapToInt(Loss::committedAhead).average().orElse(0),
                            s.stream().filter(l -> l.committedAhead() > 0).mapToDouble(Loss::committedAheadMeters).average().orElse(0),
                            100 * exposedShare, rec.length == 0 ? "–" : String.valueOf(rec[rec.length / 2]), 100 * notRecovered,
                            100 * s.stream().mapToInt(Loss::shots).sum() / n, 100 * s.stream().mapToDouble(Loss::chanceQuality).sum() / n,
                            100 * s.stream().mapToInt(Loss::goals).sum() / n, 100 * s.stream().filter(Loss::lostInOwnHalf).count() / n,
                            xgPer100(s, true), xgPer100(s, false), byQuarter(s, false), byQuarter(s, true));
                    md.append(row);
                    json.append(first ? "" : ",").append(String.format(Locale.ROOT,
                            "{\"loser\": \"%s\", \"winner\": \"%s\", \"inWindow\": %b, \"losses\": %d, \"perMatch\": %.3f, \"goalSide0\": %.3f, \"goalSide5\": %.3f, "
                                    + "\"goalSide10\": %.3f, \"committedAhead\": %.3f, \"exposed\": %.4f, \"recoveryMedian\": %d, \"notRecovered\": %.4f, \"shotsPer100\": %.3f, "
                                    + "\"xgPer100\": %.4f, \"goalsPer100\": %.4f, \"ownHalf\": %.4f, \"xgOwnHalf\": %.4f, \"xgOppHalf\": %.4f}",
                            lo, wo, w, s.size(), s.size() / matchesWithPair, s.stream().mapToInt(Loss::goalSide0).average().orElse(0),
                            s.stream().mapToInt(Loss::goalSide5).average().orElse(0), s.stream().mapToInt(Loss::goalSide10).average().orElse(0),
                            s.stream().mapToInt(Loss::committedAhead).average().orElse(0), exposedShare, rec.length == 0 ? -1 : rec[rec.length / 2],
                            notRecovered, 100 * s.stream().mapToInt(Loss::shots).sum() / n,
                            100 * s.stream().mapToDouble(Loss::chanceQuality).sum() / n, 100 * s.stream().mapToInt(Loss::goals).sum() / n,
                            s.stream().filter(Loss::lostInOwnHalf).count() / n, xgPer100(s, true), xgPer100(s, false)));
                    first = false;
                }
            }
        }
        json.append("]}");
        write(dir, md, json);
    }

    private static String byQuarter(List<Loss> s, boolean xg) {
        StringBuilder b = new StringBuilder();
        for (int q = 0; q < 4; q++) {
            int quarter = q;
            List<Loss> part = s.stream().filter(l -> l.quarter() == quarter).toList();
            if (q > 0) b.append(" / ");
            b.append(xg ? String.format(Locale.ROOT, "%.2f", part.isEmpty() ? 0 : 100 * part.stream().mapToDouble(Loss::chanceQuality).sum() / part.size())
                    : String.format(Locale.ROOT, "%.0f%%", 100.0 * part.size() / s.size()));
        }
        return b.toString();
    }

    static double xgPer100(List<Loss> s, boolean ownHalf) {
        List<Loss> part = s.stream().filter(l -> l.lostInOwnHalf() == ownHalf).toList();
        return part.isEmpty() ? 0 : 100 * part.stream().mapToDouble(Loss::chanceQuality).sum() / part.size();
    }

    /** Matches in which a side with order {@code loser} faced one with order {@code winner} (two bases, 2 games per pair). */
    private static double matchesFor(String loser, String winner, int pairs) {
        // COUNTER vs SECURE games appear in one matchup per base; a mirror matchup gives both sides the order.
        double games = 2.0 * 2 * pairs;
        return loser.equals(winner) ? games * 2 : games;
    }

    private static void write(Path dir, CharSequence md, CharSequence json) throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("summary.md"), md.toString(), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("data.json"), json.toString(), StandardCharsets.UTF_8);
    }
}
