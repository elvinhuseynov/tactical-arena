package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.TeamTactics.AfterRegain;
import com.tacticalarena.engine.model.TeamTactics.AttackFocus;
import com.tacticalarena.engine.model.TeamTactics.BuildUp;
import com.tacticalarena.engine.model.TeamTactics.DefensivePosture;
import com.tacticalarena.engine.model.TeamTactics.DefensiveWidth;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Is there a dominant plan? Plays every pair of static plans (build-up × posture × after-regain, other controls
 * at defaults) and solves the symmetric zero-sum game on points share by fictitious play. A pure-strategy
 * equilibrium means one plan is simply best; a mixed one means counterplay exists between plans.
 */
final class PayoffMatrix {
    private PayoffMatrix() {
    }

    /** Build-up × posture × after-regain, focus and width at defaults. */
    static List<String> plans() {
        List<String> plans = new ArrayList<>();
        for (BuildUp b : BuildUp.values()) {
            for (DefensivePosture p : DefensivePosture.values()) {
                for (AfterRegain r : AfterRegain.values()) plans.add(b + "," + p + ",BALANCED,BALANCED," + r);
            }
        }
        return plans;
    }

    /** Attack focus × defensive width, other controls at defaults (does one-sided focus ever pay?). */
    static List<String> focusPlans() {
        List<String> plans = new ArrayList<>();
        for (AttackFocus f : AttackFocus.values()) {
            for (DefensiveWidth w : DefensiveWidth.values()) plans.add("MIXED,MID," + f + "," + w + ",SECURE");
        }
        return plans;
    }

    static String shortName(String plan) {
        String[] v = plan.split(",");
        return v[0].charAt(0) + "-" + v[1].charAt(0) + "-" + v[2].charAt(0) + v[3].charAt(0) + "-" + v[4].charAt(0);
    }

    /** Points share of each row plan against each column plan, cells played in parallel; no report. */
    static double[][] shares(List<String> plans, int pairs, long seed, EngineBalanceConfig config) {
        int n = plans.size();
        double[][] share = new double[n][n];
        java.util.stream.IntStream.range(0, n * n).parallel().forEach(cell -> {
            int i = cell / n;
            int j = cell % n;
            if (j <= i) return;
            Matchup m = Matchup.of("STATIC:" + plans.get(i), Archetype.BALANCED, FormationId.F_4_3_3,
                    "STATIC:" + plans.get(j), Archetype.BALANCED, FormationId.F_4_3_3);
            List<GameRow> rows = PairedRunner.run("tune", m, pairs, seed, config, (match, side) -> null)
                    .stream().map(PairedRunner.Game::row).toList();
            share[i][j] = MatchupSummary.of(m, rows).pointsShareA().mean();
        });
        for (int i = 0; i < n; i++) {
            share[i][i] = 0.5;
            for (int j = 0; j < i; j++) share[i][j] = 1 - share[j][i];
        }
        return share;
    }

    /**
     * D-084 combination gate: every plan has an answer that holds it to {@link #MAX_WORST} or less, and the
     * equilibrium mixes at least {@link #MIN_SUPPORT} plans with none above {@link #MAX_WEIGHT}.
     */
    record Gate(double worstBest, String worstBestPlan, int support, double maxWeight) {
        static final double MAX_WORST = 0.45;
        static final int MIN_SUPPORT = 3;
        static final double MAX_WEIGHT = 0.5;

        boolean passes() {
            return worstBest <= MAX_WORST && support >= MIN_SUPPORT && maxWeight <= MAX_WEIGHT;
        }

        /** Penalty for the search: how far plans' worst matchups sit above the bar, squared and summed. */
        static double penalty(double[][] share) {
            double p = 0;
            for (double min : minima(share)) p += Math.pow(Math.max(0, min - MAX_WORST), 2);
            return p;
        }

        static Gate of(List<String> plans, double[][] share) {
            double[] mins = minima(share);
            int best = 0;
            for (int i = 1; i < mins.length; i++) if (mins[i] > mins[best]) best = i;
            double[] eq = fictitiousPlay(share, 200_000);
            int support = 0;
            double max = 0;
            for (double w : eq) {
                if (w >= 0.01) support++;
                max = Math.max(max, w);
            }
            return new Gate(mins[best], shortName(plans.get(best)), support, max);
        }

        String describe() {
            return String.format(Locale.ROOT, "%s: best worst-matchup %.3f (%s, needs ≤ %.2f), equilibrium support %d (needs ≥ %d), "
                    + "largest weight %.1f%% (needs ≤ %.0f%%)", passes() ? "PASS" : "FAIL", worstBest, worstBestPlan, MAX_WORST,
                    support, MIN_SUPPORT, 100 * maxWeight, 100 * MAX_WEIGHT);
        }

        private static double[] minima(double[][] share) {
            double[] mins = new double[share.length];
            for (int i = 0; i < share.length; i++) {
                double min = 1;
                for (int j = 0; j < share.length; j++) if (j != i) min = Math.min(min, share[i][j]);
                mins[i] = min;
            }
            return mins;
        }
    }

    static void run(Path dir, String suite, List<String> plans, String header, int pairs, long seed,
                    EngineBalanceConfig config) throws IOException {
        int n = plans.size();
        double[][] share = new double[n][n];
        double[][] low = new double[n][n];
        double[][] high = new double[n][n];
        List<GameRow> all = new ArrayList<>();
        List<MatchupSummary> summaries = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            share[i][i] = 0.5;
            low[i][i] = 0.5;
            high[i][i] = 0.5;
            for (int j = i + 1; j < n; j++) {
                Matchup m = Matchup.of("STATIC:" + plans.get(i), Archetype.BALANCED, FormationId.F_4_3_3,
                        "STATIC:" + plans.get(j), Archetype.BALANCED, FormationId.F_4_3_3);
                List<GameRow> rows = PairedRunner.run(suite, m, pairs, seed, config, (match, side) -> null)
                        .stream().map(PairedRunner.Game::row).toList();
                all.addAll(rows);
                MatchupSummary s = MatchupSummary.of(m, rows);
                summaries.add(s);
                share[i][j] = s.pointsShareA().mean();
                low[i][j] = s.pointsShareA().low();
                high[i][j] = s.pointsShareA().high();
                share[j][i] = 1 - share[i][j];
                low[j][i] = 1 - high[i][j];
                high[j][i] = 1 - low[i][j];
            }
        }
        double[] equilibrium = fictitiousPlay(share, 200_000);
        StringBuilder md = new StringBuilder("\n## Payoff matrix (row plan's points share vs column plan)\n\n")
                .append("Plan code = buildUp-posture-focus+width-afterRegain initials (e.g. `D-H-BB-C` = DIRECT, HIGH, BALANCED focus, BALANCED width, COUNTER).\n")
                .append("`*` marks the best response in each column. Bold rows have no losing matchup (all ≥ 0.5).\n\n| Row \\ Col |");
        plans.forEach(p -> md.append(' ').append(shortName(p)).append(" |"));
        md.append(" min | mean | equilibrium weight |\n|---|").append("---|".repeat(n + 3)).append('\n');
        for (int i = 0; i < n; i++) {
            double min = 1;
            double mean = 0;
            for (int j = 0; j < n; j++) {
                min = Math.min(min, share[i][j]);
                mean += share[i][j] / n;
            }
            String name = shortName(plans.get(i));
            md.append("| ").append(min >= 0.5 ? "**" + name + "**" : name).append(" |");
            for (int j = 0; j < n; j++) {
                boolean best = true;
                for (int k = 0; k < n; k++) if (share[k][j] > share[i][j]) best = false;
                md.append(String.format(Locale.ROOT, " %.2f%s |", share[i][j], best ? "*" : ""));
            }
            md.append(String.format(Locale.ROOT, " %.2f | %.3f | %.3f |\n", min, mean, equilibrium[i]));
        }
        md.append("\n### Combination gate (D-084)\n\n").append(Gate.of(plans, share).describe()).append('\n');
        md.append("\n### Approximate equilibrium (fictitious play, 200k iterations)\n\n");
        for (int i = 0; i < n; i++) {
            if (equilibrium[i] >= 0.01) md.append(String.format(Locale.ROOT, "- `%s` (%s): %.1f%%\n", shortName(plans.get(i)), plans.get(i), 100 * equilibrium[i]));
        }
        Reports.write(dir, suite, header, all, summaries, Map.of(), md.toString());
    }

    /** Row player's mixed strategy in the symmetric zero-sum game with payoff share − 0.5. */
    static double[] fictitiousPlay(double[][] share, int iterations) {
        int n = share.length;
        double[] counts = new double[n];
        double[] payoffAgainstMix = new double[n];
        int current = 0;
        for (int t = 0; t < iterations; t++) {
            counts[current]++;
            for (int i = 0; i < n; i++) payoffAgainstMix[i] += share[i][current] - 0.5;
            int best = 0;
            for (int i = 1; i < n; i++) if (payoffAgainstMix[i] > payoffAgainstMix[best]) best = i;
            current = best;
        }
        double[] mix = new double[n];
        for (int i = 0; i < n; i++) mix[i] = counts[i] / iterations;
        return mix;
    }
}
