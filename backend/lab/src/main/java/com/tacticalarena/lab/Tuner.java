package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.model.FormationId;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * D-084 balance search: coordinate descent over documented coefficients (the D-072 method) with a combination-aware
 * objective. Every number it looks at comes from fixed plans and PASSIVE sides on the tuning seeds, never from
 * bot-vs-bot results:
 * <ul>
 *   <li>each single control vs PASSIVE defaults near 0.5 (sum of squared distances);</li>
 *   <li>the combination gate on both plan matrices (how far each plan's worst matchup sits above 0.45);</li>
 *   <li>goals, shots and pass completion of mirrored PASSIVE matches inside their reference ranges.</li>
 * </ul>
 * It does not edit the engine: the values it reports are copied into {@code EngineBalanceConfig.defaults()} by hand,
 * with a version bump, and then validated at full size on tuning and holdout seeds ({@code lab gate}).
 */
final class Tuner {
    private Tuner() {
    }

    record Knob(String path, double step, double min, double max) {
    }

    /** The coefficients the search may move, each with its starting step and hard bounds. */
    static final List<Knob> KNOBS = List.of(
            new Knob("choice.counterProgressBoost", 0.1, 0.0, 1.0),
            new Knob("movement.counterCommitUnits", 600, 0, 4000),
            new Knob("choice.secureSafetyBoost", 0.3, 0.0, 2.0),
            new Knob("choice.regainWindowSeconds", 3, 4, 20),
            new Knob("choice.preferredLengthShortM", 2, 6, 16),
            new Knob("choice.preferredLengthDirectM", 3, 20, 36),
            new Knob("choice.lengthPenaltyPer10m", 0.2, 0.0, 2.0),
            new Knob("movement.runnerLineOffsetDirect", 150, -800, 0),
            new Knob("movement.runnerLineOffsetShort", 200, -1500, -300),
            new Knob("movement.postureShiftHigh", 300, 0, 1800),
            new Knob("movement.compactHigh", 0.1, 0.6, 1.0),
            new Knob("movement.forwardFollowHigh", 0.2, 0.4, 1.0),
            new Knob("movement.widthWide", 0.05, 0.8, 1.0),
            new Knob("choice.targetDefender", 0.15, 0.0, 1.0),
            new Knob("choice.shotBias", 0.2, -2.5, 0.0),
            new Knob("shooting.bias", 0.05, 1.8, 2.5));

    record Score(double total, double sweep, double matrix, double focus, double realism, Map<String, Double> controls,
                 PayoffMatrix.Gate gate, PayoffMatrix.Gate focusGate, double[] realismValues) {
    }

    /** Single-control points shares vs PASSIVE defaults (the defaults themselves are left out). */
    static Map<String, Double> sweep(int pairs, long seed, EngineBalanceConfig config) {
        Map<String, Double> shares = new LinkedHashMap<>();
        List<Lab.Variant> variants = Lab.variants().stream().filter(v -> !List.of("MIXED", "MID", "BALANCED", "SECURE", "NONE")
                .contains(v.value())).toList();
        double[] result = new double[variants.size()];
        java.util.stream.IntStream.range(0, variants.size()).parallel().forEach(i -> {
            Lab.Variant v = variants.get(i);
            Matchup m = Matchup.adjusted("PASSIVE", Archetype.BALANCED, FormationId.F_4_3_3, "PASSIVE", Archetype.BALANCED,
                    FormationId.F_4_3_3, v.control() + "=" + v.value(), v.adjust());
            List<GameRow> rows = PairedRunner.run("tune", m, pairs, seed, config, (match, side) -> null)
                    .stream().map(PairedRunner.Game::row).toList();
            result[i] = MatchupSummary.of(m, rows).pointsShareA().mean();
        });
        for (int i = 0; i < variants.size(); i++) shares.put(variants.get(i).control() + "=" + variants.get(i).value(), result[i]);
        return shares;
    }

    static Score score(EngineBalanceConfig config, int sweepPairs, int matrixPairs, long seed) {
        Map<String, Double> controls = sweep(sweepPairs, seed, config);
        double sweep = 0;
        for (double s : controls.values()) sweep += (s - 0.5) * (s - 0.5);
        List<String> plans = PayoffMatrix.plans();
        List<String> focusPlans = PayoffMatrix.focusPlans();
        double[][] matrix = PayoffMatrix.shares(plans, matrixPairs, seed, config);
        double[][] focus = PayoffMatrix.shares(focusPlans, matrixPairs, seed, config);
        double[] r = Realism.quick(100, seed, config);
        double realism = 0.005 * (Math.pow(outside(r[0], 2.5, 2.9) / 0.2, 2) + Math.pow(outside(r[1], 22, 28) / 3, 2)
                + Math.pow(outside(r[2], 0.78, 0.85) / 0.02, 2));
        double m = 10 * PayoffMatrix.Gate.penalty(matrix);
        double f = 10 * PayoffMatrix.Gate.penalty(focus);
        return new Score(sweep + m + f + realism, sweep, m, f, realism, controls, PayoffMatrix.Gate.of(plans, matrix),
                PayoffMatrix.Gate.of(focusPlans, focus), r);
    }

    private static double outside(double v, double lo, double hi) {
        return v < lo ? lo - v : v > hi ? v - hi : 0;
    }

    static void run(Path dir, String header, int sweepPairs, int matrixPairs, int passes, long seed,
                    EngineBalanceConfig start) throws IOException {
        List<String> log = new ArrayList<>();
        EngineBalanceConfig current = start;
        Score best = score(current, sweepPairs, matrixPairs, seed);
        record(dir, header, log, "start", best, current, sweepPairs, matrixPairs);
        double[] steps = KNOBS.stream().mapToDouble(Knob::step).toArray();
        for (int pass = 0; pass < passes; pass++) {
            for (int k = 0; k < KNOBS.size(); k++) {
                Knob knob = KNOBS.get(k);
                for (int sign : new int[]{1, -1}) {
                    boolean moved = false;
                    for (int tries = 0; tries < 4; tries++) {
                        double now = Configs.get(current, knob.path());
                        double next = Math.max(knob.min(), Math.min(knob.max(), now + sign * steps[k]));
                        if (Math.abs(next - now) < 1e-9) break;
                        EngineBalanceConfig candidate = Configs.with(current, knob.path(), next);
                        Score s = score(candidate, sweepPairs, matrixPairs, seed);
                        String step = String.format(Locale.ROOT, "pass %d %s %s → %s", pass + 1, knob.path(), fmt(now), fmt(next));
                        if (s.total() < best.total() - 1e-4) {
                            current = candidate;
                            best = s;
                            moved = true;
                            record(dir, header, log, step + " ACCEPT", s, current, sweepPairs, matrixPairs);
                        } else {
                            record(dir, header, log, step + " reject", s, current, sweepPairs, matrixPairs);
                            break;
                        }
                    }
                    if (moved) break;
                }
            }
            for (int k = 0; k < steps.length; k++) steps[k] /= 2;
        }
    }

    private static String fmt(double v) {
        return Math.abs(v - Math.rint(v)) < 1e-9 ? String.valueOf((long) Math.rint(v)) : String.format(Locale.ROOT, "%.3f", v);
    }

    private static void record(Path dir, String header, List<String> log, String step, Score s, EngineBalanceConfig current,
                               int sweepPairs, int matrixPairs) throws IOException {
        String line = String.format(Locale.ROOT, "| %s | %.4f | %.4f | %.4f | %.4f | %.4f | %.2f / %.1f / %.1f%% | %.3f | %.3f |",
                step, s.total(), s.sweep(), s.matrix(), s.focus(), s.realism(), s.realismValues()[0], s.realismValues()[1],
                100 * s.realismValues()[2], s.gate().worstBest(), s.focusGate().worstBest());
        System.out.println(line);
        System.out.flush();
        log.add(line);
        StringBuilder md = new StringBuilder("# Suite `tune`\n\n").append(header).append(String.format(Locale.ROOT,
                "\n\nCoordinate descent (D-072 method, D-084 objective): %d pairs per sweep control, %d pairs per matrix cell, "
                        + "tuning seeds only; fixed plans and PASSIVE sides, never bot-vs-bot.\n\n", sweepPairs, matrixPairs))
                .append("| Step | Objective | Sweep | Matrix | Focus matrix | Realism | Goals / shots / completion | Matrix best worst | Focus best worst |\n")
                .append("|---|---:|---:|---:|---:|---:|---|---:|---:|\n");
        log.forEach(l -> md.append(l).append('\n'));
        md.append("\n## Current values\n\n| Coefficient | Value |\n|---|---:|\n");
        for (Knob k : KNOBS) md.append("| `").append(k.path()).append("` | ").append(fmt(Configs.get(current, k.path()))).append(" |\n");
        md.append("\n## Last scored single controls\n\n| Control | Points share |\n|---|---:|\n");
        s.controls().forEach((c, v) -> md.append(String.format(Locale.ROOT, "| %s | %.3f |\n", c, v)));
        md.append("\nMatrix gate: ").append(s.gate().describe()).append("\n\nFocus gate: ").append(s.focusGate().describe()).append('\n');
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("summary.md"), md.toString(), StandardCharsets.UTF_8);
    }
}
