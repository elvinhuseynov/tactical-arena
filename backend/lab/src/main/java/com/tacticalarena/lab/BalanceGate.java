package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * D-084: a balance version is signed off only if this passes. Both plan matrices must pass the combination gate on
 * the tuning seeds and on unseen holdout seeds, every single control must stay within 0.35–0.65 of PASSIVE defaults,
 * and mirrored PASSIVE realism must keep goals, shots and pass completion in their reference ranges.
 */
final class BalanceGate {
    private BalanceGate() {
    }

    /** @return true if every check passes */
    static boolean run(Path dir, String header, int matrixPairs, long tuningSeed, long holdoutSeed,
                       EngineBalanceConfig config) throws IOException {
        List<String[]> checks = new ArrayList<>();
        for (long seed : new long[]{tuningSeed, holdoutSeed}) {
            String seeds = seed == tuningSeed ? "tuning seeds" : "holdout seeds";
            PayoffMatrix.Gate g = PayoffMatrix.Gate.of(PayoffMatrix.plans(), PayoffMatrix.shares(PayoffMatrix.plans(), matrixPairs, seed, config));
            checks.add(new String[]{"Plan matrix, " + seeds, g.describe(), String.valueOf(g.passes())});
            PayoffMatrix.Gate f = PayoffMatrix.Gate.of(PayoffMatrix.focusPlans(), PayoffMatrix.shares(PayoffMatrix.focusPlans(), matrixPairs, seed, config));
            checks.add(new String[]{"Focus matrix, " + seeds, f.describe(), String.valueOf(f.passes())});
        }
        Map<String, Double> sweep = Tuner.sweep(1000, tuningSeed, config);
        double lo = sweep.values().stream().mapToDouble(Double::doubleValue).min().orElseThrow();
        double hi = sweep.values().stream().mapToDouble(Double::doubleValue).max().orElseThrow();
        checks.add(new String[]{"Single controls within 0.35–0.65", String.format(Locale.ROOT, "%.3f – %.3f", lo, hi),
                String.valueOf(lo >= 0.35 && hi <= 0.65)});
        double[] r = Realism.quick(300, tuningSeed, config);
        checks.add(new String[]{"Goals 2.5–2.9", String.format(Locale.ROOT, "%.2f", r[0]), String.valueOf(r[0] >= 2.5 && r[0] <= 2.9)});
        checks.add(new String[]{"Shots 22–28", String.format(Locale.ROOT, "%.1f", r[1]), String.valueOf(r[1] >= 22 && r[1] <= 28)});
        checks.add(new String[]{"Pass completion 78–85%", String.format(Locale.ROOT, "%.1f%%", 100 * r[2]),
                String.valueOf(r[2] >= 0.78 && r[2] <= 0.85)});
        boolean all = checks.stream().allMatch(c -> Boolean.parseBoolean(c[2]));
        StringBuilder md = new StringBuilder("# Suite `gate`\n\n").append(header).append(String.format(Locale.ROOT,
                "\n\n%d pairs per matrix cell; sweep 1000 pairs; realism 300 matches per squad. **%s**\n\n| Check | Result | Pass |\n|---|---|---|\n",
                matrixPairs, all ? "PASS" : "FAIL"));
        for (String[] c : checks) md.append("| ").append(c[0]).append(" | ").append(c[1]).append(" | ").append(Boolean.parseBoolean(c[2]) ? "yes" : "**no**").append(" |\n");
        md.append("\n## Single controls\n\n| Control | Points share |\n|---|---:|\n");
        sweep.forEach((k, v) -> md.append(String.format(Locale.ROOT, "| %s | %.3f |\n", k, v)));
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("summary.md"), md.toString(), StandardCharsets.UTF_8);
        System.out.println(md);
        return all;
    }
}
