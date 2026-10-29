package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.policy.MatchRunner.PlayedMatch;
import com.tacticalarena.engine.policy.Observations;
import com.tacticalarena.engine.policy.PolicyContext;
import com.tacticalarena.engine.policy.RoundObservation;
import com.tacticalarena.engine.validation.PublicProjection;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * D-039: what each opponent setting looks like from the other side, measured with the COUNTER bot's own
 * single-round readings against a PASSIVE observer. Its perception thresholds are the midpoints between neighbouring
 * settings, so a re-balance can re-derive them reproducibly instead of from bot-vs-bot results.
 */
final class Scales {
    private static final String[] NAMES = {"lineM", "pressure", "passM", "leftShare", "centralShare", "sideShare"};

    private Scales() {
    }

    /** Per game, the observer's mean single-round reading of the opponent (side A). */
    private static double[] observe(PlayedMatch match, TeamId sideOfA) {
        TeamId observer = sideOfA.opponent();
        double[] sum = new double[NAMES.length];
        int[] n = new int[NAMES.length];
        for (RoundResult r : match.rounds()) {
            PolicyContext ctx = new PolicyContext(observer, PublicProjection.of(r.nextState()), null,
                    List.of(new RoundObservation(r.publicSummary(), r.events(), r.replay())));
            double[] lanes = Observations.opponentAttackLanes(ctx, 1);
            boolean lanesSeen = lanes[0] + lanes[1] + lanes[2] > 0;
            double[] v = {Observations.opponentLineDepthM(ctx, 1), Observations.pressureOnOurPasses(ctx, 1),
                    Observations.opponentPassLengthM(ctx, 1), lanesSeen ? lanes[0] : Double.NaN,
                    lanesSeen ? lanes[1] : Double.NaN, lanesSeen ? lanes[0] + lanes[2] : Double.NaN};
            for (int i = 0; i < v.length; i++) {
                if (!Double.isNaN(v[i])) {
                    sum[i] += v[i];
                    n[i]++;
                }
            }
        }
        double[] mean = new double[NAMES.length];
        for (int i = 0; i < mean.length; i++) mean[i] = n[i] == 0 ? Double.NaN : sum[i] / n[i];
        return mean;
    }

    static void run(Path dir, String header, int pairs, long seed, EngineBalanceConfig config) throws IOException {
        Archetype b = Archetype.BALANCED;
        FormationId f = FormationId.F_4_3_3;
        Map<String, double[]> means = new LinkedHashMap<>();
        StringBuilder md = new StringBuilder("# Suite `scales`\n\n").append(header).append("\n\n")
                .append("Opponent (side A) plays one setting changed from the defaults; a PASSIVE observer reads it with the ")
                .append("COUNTER bot's single-round observations (D-039). Means over all rounds of all games.\n\n| Setting |");
        for (String name : NAMES) md.append(' ').append(name).append(" |");
        md.append("\n|---|").append("---|".repeat(NAMES.length)).append('\n');
        for (Lab.Variant variant : Lab.variants()) {
            if (variant.control().equals("targetedOrder") || variant.control().equals("afterRegain")) continue;
            Matchup m = Matchup.adjusted("PASSIVE", b, f, "PASSIVE", b, f, variant.control() + "=" + variant.value(), variant.adjust());
            List<PairedRunner.Game<double[]>> games = PairedRunner.run("scales", m, pairs, seed, config, Scales::observe);
            double[] mean = new double[NAMES.length];
            for (int i = 0; i < NAMES.length; i++) {
                int metric = i;
                mean[i] = games.stream().mapToDouble(g -> g.metrics()[metric]).filter(v -> !Double.isNaN(v)).average().orElse(Double.NaN);
            }
            String key = variant.control() + "=" + variant.value();
            means.put(key, mean);
            md.append("| ").append(key).append(" |");
            for (double v : mean) md.append(String.format(Locale.ROOT, " %.3f |", v));
            md.append('\n');
        }
        md.append("\n## Thresholds (midpoints between neighbouring settings)\n\n| Constant | Value | Between |\n|---|---:|---|\n");
        threshold(md, "LOW_LINE_M", means, 0, "defensivePosture=LOW", "defensivePosture=MID");
        threshold(md, "HIGH_LINE_M", means, 0, "defensivePosture=MID", "defensivePosture=HIGH");
        threshold(md, "HIGH_PRESSURE", means, 1, "defensivePosture=MID", "defensivePosture=HIGH");
        threshold(md, "SHORT_PASSING_M", means, 2, "buildUp=SHORT", "buildUp=MIXED");
        threshold(md, "LONG_PASSING_M", means, 2, "buildUp=MIXED", "buildUp=DIRECT");
        threshold(md, "FLANK_SHARE", means, 3, "attackFocus=BALANCED", "attackFocus=LEFT");
        threshold(md, "CENTRAL_SHARE", means, 4, "attackFocus=BALANCED", "attackFocus=CENTER");
        threshold(md, "WIDE_SHARE", means, 5, "attackFocus=BALANCED", "attackFocus=LEFT");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("summary.md"), md.toString());
    }

    private static void threshold(StringBuilder md, String name, Map<String, double[]> means, int metric, String a, String b) {
        double value = (means.get(a)[metric] + means.get(b)[metric]) / 2;
        md.append(String.format(Locale.ROOT, "| %s | %.2f | %s / %s |%n", name, value, a, b));
    }
}
