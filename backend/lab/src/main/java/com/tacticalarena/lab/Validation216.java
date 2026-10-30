package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.model.FormationId;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * D-085 full validation on seeds never used before. Screens all 216 × 216 plan pairings on few pairs, confirms every
 * plan's best answers on many pairs on a second fresh seed set, re-checks the strongest plans with other squads and
 * formations, and repeats the single-control and realism checks. Reports; never tunes.
 */
final class Validation216 {
    private Validation216() {
    }

    static final long SCREEN_SEED = 2_000_001;
    static final long CONFIRM_SEED = 3_000_001;
    private static final double ANSWER = 0.55;

    record Side(Archetype squad, FormationId formation) {
    }

    record Profile(String label, Side target, Side challenger) {
    }

    static final List<Profile> PROFILES = List.of(
            new Profile("Possession squads, 4-3-3", new Side(Archetype.POSSESSION, FormationId.F_4_3_3), new Side(Archetype.POSSESSION, FormationId.F_4_3_3)),
            new Profile("Counter squads, 4-4-2", new Side(Archetype.COUNTER, FormationId.F_4_4_2), new Side(Archetype.COUNTER, FormationId.F_4_4_2)),
            new Profile("Possession 4-2-3-1 (plan) vs Counter 4-4-2 (answers)", new Side(Archetype.POSSESSION, FormationId.F_4_2_3_1), new Side(Archetype.COUNTER, FormationId.F_4_4_2)),
            new Profile("Counter 4-4-2 (plan) vs Possession 4-2-3-1 (answers)", new Side(Archetype.COUNTER, FormationId.F_4_4_2), new Side(Archetype.POSSESSION, FormationId.F_4_2_3_1)));

    private static double share(String a, Side sa, String b, Side sb, int pairs, long seed, EngineBalanceConfig config) {
        Matchup m = Matchup.of("STATIC:" + a, sa.squad(), sa.formation(), "STATIC:" + b, sb.squad(), sb.formation());
        List<GameRow> rows = PairedRunner.run("validate", m, pairs, seed, config, (match, side) -> null).stream().map(PairedRunner.Game::row).toList();
        return MatchupSummary.of(m, rows).pointsShareA().mean();
    }

    private static Estimate estimate(String a, Side sa, String b, Side sb, int pairs, long seed, EngineBalanceConfig config) {
        Matchup m = Matchup.of("STATIC:" + a, sa.squad(), sa.formation(), "STATIC:" + b, sb.squad(), sb.formation());
        List<GameRow> rows = PairedRunner.run("validate", m, pairs, seed, config, (match, side) -> null).stream().map(PairedRunner.Game::row).toList();
        return MatchupSummary.of(m, rows).pointsShareA();
    }

    /** Best confirmed answer to {@code target}: the {@code from}..{@code to} best screened challengers, re-tested. */
    private static Object[] confirm(String target, Side ts, List<String> ranked, Side cs, int from, int to, int pairs,
                                    EngineBalanceConfig config) {
        Estimate best = null;
        String bestPlan = null;
        for (int k = from; k < Math.min(to, ranked.size()); k++) {
            Estimate e = estimate(ranked.get(k), cs, target, ts, pairs, CONFIRM_SEED, config);
            if (best == null || e.mean() > best.mean()) {
                best = e;
                bestPlan = ranked.get(k);
            }
        }
        return new Object[]{bestPlan, best};
    }

    static void run(Path dir, String header, int screenPairs, int confirmPairs, EngineBalanceConfig config) throws IOException {
        long start = System.nanoTime();
        List<String> plans = Investigation.allPlans();
        int n = plans.size();
        Side base = new Side(Archetype.BALANCED, FormationId.F_4_3_3);
        double[][] share = PayoffMatrix.shares(plans, screenPairs, SCREEN_SEED, config);
        System.out.printf(Locale.ROOT, "validate216 screen done in %.0fs%n", (System.nanoTime() - start) / 1e9);
        // Saved at once, so a later failure cannot lose an hour of matches.
        Files.createDirectories(dir);
        StringBuilder raw = new StringBuilder("{\"plans\": [");
        for (int i = 0; i < n; i++) raw.append(i == 0 ? "" : ",").append('"').append(PayoffMatrix.shortName(plans.get(i))).append('"');
        raw.append("], \"share\": [");
        for (int i = 0; i < n; i++) {
            raw.append(i == 0 ? "[" : ",[");
            for (int j = 0; j < n; j++) raw.append(j == 0 ? "" : ",").append(String.format(Locale.ROOT, "%.4f", share[i][j]));
            raw.append(']');
        }
        Files.writeString(dir.resolve("screen.json"), raw.append("]}").toString(), StandardCharsets.UTF_8);

        double[] eq = PayoffMatrix.fictitiousPlay(share, 400_000);
        double[] mean = new double[n];
        for (int i = 0; i < n; i++) mean[i] = Arrays.stream(share[i]).average().orElse(0);

        // Every plan's best answers: top 2 screened challengers, then 8 more for any plan still without one.
        String[] answer = new String[n];
        Estimate[] answerShare = new Estimate[n];
        IntStream.range(0, n).parallel().forEach(i -> {
            int target = i;
            List<String> ranked = IntStream.range(0, n).filter(j -> j != target).boxed()
                    .sorted(Comparator.comparingDouble(j -> -share[j][target])).map(plans::get).toList();
            Object[] r = confirm(plans.get(i), base, ranked, base, 0, 2, confirmPairs, config);
            if (((Estimate) r[1]).mean() < ANSWER) {
                Object[] more = confirm(plans.get(i), base, ranked, base, 2, 10, confirmPairs, config);
                if (((Estimate) more[1]).mean() > ((Estimate) r[1]).mean()) r = more;
            }
            answer[i] = (String) r[0];
            answerShare[i] = (Estimate) r[1];
        });
        System.out.printf(Locale.ROOT, "validate216 confirm done in %.0fs%n", (System.nanoTime() - start) / 1e9);
        StringBuilder confirmed = new StringBuilder("[");
        for (int i = 0; i < n; i++) confirmed.append(i == 0 ? "" : ",").append(String.format(Locale.ROOT, "{\"plan\": \"%s\", \"answer\": \"%s\", \"share\": %s}",
                PayoffMatrix.shortName(plans.get(i)), PayoffMatrix.shortName(answer[i]), answerShare[i].json()));
        Files.writeString(dir.resolve("confirm.json"), confirmed.append(']').toString(), StandardCharsets.UTF_8);

        Integer[] byStrength = IntStream.range(0, n).boxed().sorted(Comparator.comparingDouble(i -> answerShare[i].mean())).toArray(Integer[]::new);
        List<Integer> noAnswer = IntStream.range(0, n).filter(i -> answerShare[i].mean() < ANSWER).boxed().toList();

        // Strongest plans: fewest good answers (lowest best-answer share), plus everything in the equilibrium.
        Set<Integer> targets = new LinkedHashSet<>();
        for (int k = 0; k < 6; k++) targets.add(byStrength[k]);
        IntStream.range(0, n).boxed().sorted(Comparator.comparingDouble(i -> -eq[i])).limit(4).filter(i -> eq[i] >= 0.01).forEach(targets::add);
        Map<String, List<String>> profileRows = new LinkedHashMap<>();
        for (Profile p : PROFILES) {
            List<String> rows = new ArrayList<>();
            for (int t : targets) {
                String target = plans.get(t);
                double[] screen = new double[n];
                IntStream.range(0, n).parallel().forEach(j -> screen[j] = j == t ? -1 : share(plans.get(j), p.challenger(), target, p.target(), 20, SCREEN_SEED, config));
                List<String> ranked = IntStream.range(0, n).filter(j -> j != t).boxed().sorted(Comparator.comparingDouble(j -> -screen[j])).map(plans::get).toList();
                Object[] r = confirm(target, p.target(), ranked, p.challenger(), 0, 3, confirmPairs, config);
                Estimate e = (Estimate) r[1];
                rows.add(String.format(Locale.ROOT, "| `%s` | `%s` | %s | %s |", PayoffMatrix.shortName(target), PayoffMatrix.shortName((String) r[0]),
                        e.format(3), e.mean() >= ANSWER ? "yes" : "**no**"));
            }
            profileRows.put(p.label(), rows);
            System.out.printf(Locale.ROOT, "validate216 profile %s done in %.0fs%n", p.label(), (System.nanoTime() - start) / 1e9);
        }

        Map<String, Double> sweep = Tuner.sweep(1000, CONFIRM_SEED, config);
        double[] realism = Realism.quick(100, CONFIRM_SEED, config);

        StringBuilder md = new StringBuilder("# Suite `validate216`\n\n").append(header).append(String.format(Locale.ROOT,
                "\n\nFresh seeds: screen base %d, confirmation base %d (never used for tuning or earlier reports). All %d × %d pairings of "
                        + "the 216 plans screened on %d pairs (Balanced squads, 4-3-3); every plan's 2 best screened answers re-tested on %d pairs "
                        + "(10 for plans still without one). An answer takes ≥ %.2f, holding the plan to ≤ %.2f. Fixed plans, never bots.\n\n",
                SCREEN_SEED, CONFIRM_SEED, n, n, screenPairs, confirmPairs, ANSWER, 1 - ANSWER));
        md.append(String.format(Locale.ROOT, "## Summary\n\n- Plans with a confirmed answer: **%d of %d**.\n", n - noAnswer.size(), n));
        md.append("- Plans without one: ").append(noAnswer.isEmpty() ? "none" : noAnswer.stream().map(i -> String.format(Locale.ROOT, "`%s` (best answer `%s` %s)",
                PayoffMatrix.shortName(plans.get(i)), PayoffMatrix.shortName(answer[i]), answerShare[i].format(3))).reduce((a, b) -> a + ", " + b).orElse("")).append('\n');
        int support = (int) Arrays.stream(eq).filter(w -> w >= 0.01).count();
        double maxW = Arrays.stream(eq).max().orElse(0);
        md.append(String.format(Locale.ROOT, "- Screened equilibrium over all 216 plans: %d plans at ≥ 1%%, largest %.0f%%. On %d-pair cells this is indicative only.\n", support, 100 * maxW, screenPairs));
        String[] controls = {"Build-up", "Block", "Attack focus", "Defensive width", "After regain"};
        md.append("\n## Equilibrium weight by order\n\n| Order | Weight by value |\n|---|---|\n");
        for (int c = 0; c < 5; c++) {
            Map<String, Double> w = new LinkedHashMap<>();
            for (int i = 0; i < n; i++) w.merge(plans.get(i).split(",")[c], eq[i], Double::sum);
            md.append("| ").append(controls[c]).append(" | ").append(w.entrySet().stream().map(e -> String.format(Locale.ROOT, "%s %.0f%%", e.getKey(), 100 * e.getValue()))
                    .reduce((a, b) -> a + ", " + b).orElse("")).append(" |\n");
        }
        md.append("\n## Equilibrium plans (screen)\n\n| Plan | Weight | Screened mean | Best confirmed answer | Its share |\n|---|---:|---:|---|---|\n");
        IntStream.range(0, n).boxed().filter(i -> eq[i] >= 0.01).sorted(Comparator.comparingDouble(i -> -eq[i])).forEach(i -> md.append(String.format(Locale.ROOT,
                "| `%s` | %.0f%% | %.3f | `%s` | %s |\n", PayoffMatrix.shortName(plans.get(i)), 100 * eq[i], mean[i], PayoffMatrix.shortName(answer[i]), answerShare[i].format(3))));
        md.append("\n## Hardest plans to answer (lowest best-answer share, Balanced 4-3-3)\n\n| Plan | Best confirmed answer | Its share | Screened mean |\n|---|---|---|---:|\n");
        for (int k = 0; k < 15; k++) {
            int i = byStrength[k];
            md.append(String.format(Locale.ROOT, "| `%s` | `%s` | %s | %.3f |\n", PayoffMatrix.shortName(plans.get(i)), PayoffMatrix.shortName(answer[i]), answerShare[i].format(3), mean[i]));
        }
        md.append("\n## Other squads and formations\n\nThe hardest and equilibrium plans above, re-checked: all 215 challengers screened on 20 pairs, the best 3 re-tested on ")
                .append(confirmPairs).append(" pairs.\n");
        for (Map.Entry<String, List<String>> e : profileRows.entrySet()) {
            md.append("\n### ").append(e.getKey()).append("\n\n| Plan | Best confirmed answer | Its share | Has an answer |\n|---|---|---|---|\n");
            e.getValue().forEach(r -> md.append(r).append('\n'));
        }
        double lo = sweep.values().stream().mapToDouble(Double::doubleValue).min().orElseThrow();
        double hi = sweep.values().stream().mapToDouble(Double::doubleValue).max().orElseThrow();
        md.append(String.format(Locale.ROOT, "\n## Single controls and realism (confirmation seeds)\n\n- Single controls vs PASSIVE defaults (1000 pairs): %.3f – %.3f (limit 0.35–0.65).\n", lo, hi));
        sweep.forEach((k, v) -> md.append(String.format(Locale.ROOT, "  - %s %.3f%s\n", k, v, v < 0.35 || v > 0.65 ? " **out of range**" : "")));
        md.append(String.format(Locale.ROOT, "- Realism (300 mirrored matches): goals %.2f (2.5–2.9), shots %.1f (22–28), pass completion %.1f%% (78–85%%).\n",
                realism[0], realism[1], 100 * realism[2]));
        md.append(String.format(Locale.ROOT, "\nRun time %.0f s.\n", (System.nanoTime() - start) / 1e9));

        StringBuilder json = new StringBuilder("{\"plans\": [");
        for (int i = 0; i < n; i++) json.append(i == 0 ? "" : ",").append(String.format(Locale.ROOT,
                "{\"plan\": \"%s\", \"eq\": %.5f, \"mean\": %.4f, \"answer\": \"%s\", \"answerShare\": %s}", PayoffMatrix.shortName(plans.get(i)), eq[i], mean[i],
                PayoffMatrix.shortName(answer[i]), answerShare[i].json()));
        json.append("]}");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("summary.md"), md.toString(), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("data.json"), json.toString(), StandardCharsets.UTF_8);
        System.out.println(md);
    }
}
