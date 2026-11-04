package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.OutfieldAttributes;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.policy.MatchRunner;
import com.tacticalarena.engine.policy.Policies;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

/**
 * D-085 variants: baseline (mechanics off), local overload only, Secure escape only, and both. Each is measured on the
 * same seeds: realism, turnovers and where balls are won back, chances after failed counters, Counter vs Secure,
 * tactical diversity in both plan matrices, and how much +10 pace or +10 passing for one side is worth.
 */
final class D085Variants {
    private D085Variants() {
    }

    /** Switches one D-085 to D-088 part off, leaving everything else as it is. */
    static EngineBalanceConfig off(EngineBalanceConfig c, String... parts) {
        for (String part : parts) {
            c = switch (part) {
                case "overload" -> Configs.with(Configs.with(c, "transitions.chaseWeight", 1.0), "transitions.perPlayer", 0.0);
                case "p1" -> Configs.with(c, "recovery.windowSeconds", 0.0);
                case "p2" -> Configs.with(Configs.with(c, "exposure.lossWeight", 0.0), "exposure.opportunity", 0.0);
                case "p3" -> Configs.with(Configs.with(c, "regainOrders.conditional", 0.0), "transitions.secureEscape", 0.0);
                default -> throw new IllegalArgumentException(part);
            };
        }
        return c;
    }

    /** The D-085 overload, D-086 recovery and D-087 exposure values that were on in balance-0.7.1 to 0.7.4. */
    static final double CHASE_WEIGHT = 0.4;
    static final double PER_PLAYER = 0.3;
    static final double RECOVERY_WINDOW_SECONDS = 10;
    static final double EXPOSURE_LOSS_WEIGHT = 0.6;
    static final double EXPOSURE_OPPORTUNITY = 0.6;

    /**
     * Balance-0.8.0 (D-096) switched the overload, P1 and P2 off in the defaults. This puts them back with their 0.7.4
     * values, so the D-085 and D-086 experiments start from the configuration their reports describe.
     */
    static EngineBalanceConfig legacy(EngineBalanceConfig c) {
        c = Configs.with(Configs.with(c, "transitions.chaseWeight", CHASE_WEIGHT), "transitions.perPlayer", PER_PLAYER);
        c = Configs.with(c, "recovery.windowSeconds", RECOVERY_WINDOW_SECONDS);
        return Configs.with(Configs.with(c, "exposure.lossWeight", EXPOSURE_LOSS_WEIGHT), "exposure.opportunity", EXPOSURE_OPPORTUNITY);
    }

    /** The D-085 experiment as first run: overload and the (then unbounded) SECURE escape, D-086 to D-088 off. */
    static Map<String, EngineBalanceConfig> variants(EngineBalanceConfig defaults) {
        defaults = legacy(defaults);
        EngineBalanceConfig none = off(defaults, "overload", "p1", "p2", "p3");
        double escape = defaults.transitions().secureEscape();
        Map<String, EngineBalanceConfig> v = new LinkedHashMap<>();
        v.put("Baseline", none);
        v.put("Overload only", off(defaults, "p1", "p2", "p3"));
        v.put("Secure escape only", Configs.with(none, "transitions.secureEscape", escape));
        v.put("Both", Configs.with(off(defaults, "p1", "p2", "p3"), "transitions.secureEscape", escape));
        return v;
    }

    /** D-086 to D-088: each part alone, together, and on top of D-085 overload. */
    static Map<String, EngineBalanceConfig> stages(EngineBalanceConfig defaults) {
        defaults = legacy(defaults);
        Map<String, EngineBalanceConfig> v = new LinkedHashMap<>();
        v.put("Baseline", off(defaults, "overload", "p1", "p2", "p3"));
        v.put("P1 recovery", off(defaults, "overload", "p2", "p3"));
        v.put("P2 exposure", off(defaults, "overload", "p1", "p3"));
        v.put("P3 regain orders", off(defaults, "overload", "p1", "p2"));
        v.put("P1+P2+P3", off(defaults, "overload"));
        v.put("Overload", off(defaults, "p1", "p2", "p3"));
        v.put("Overload+P1", off(defaults, "p2", "p3"));
        v.put("All", defaults);
        return v;
    }

    /** Points share of side A over paired, side-swapped seeds, both sides on {@code plan}, A's outfielders boosted. */
    static Estimate boosted(String plan, UnaryOperator<OutfieldAttributes> boost, int pairs, long seed, EngineBalanceConfig config) {
        double[] units = new double[pairs];
        IntStream.range(0, pairs).parallel().forEach(pair -> {
            long fixture = PairedRunner.fixtureSeed(seed, pair);
            double sum = 0;
            for (TeamId sideOfA : TeamId.values()) {
                MatchState s = Squads.createFixture(new FixtureOptions(Archetype.BALANCED, Archetype.BALANCED,
                        FormationId.F_4_3_3, FormationId.F_4_3_3, fixture));
                List<PlayerState> players = s.players().stream().map(p -> p.teamId() == sideOfA && p.attributes() instanceof OutfieldAttributes o
                        ? new PlayerState(p.id(), p.name(), p.teamId(), p.position(), p.slot(), p.role(), p.zone(), p.x(), p.y(), p.energy(), boost.apply(o))
                        : p).toList();
                s = new MatchState(s.engineVersion(), s.balanceVersion(), 0, 0, s.score(), s.ball(), null, players,
                        s.activeOrders(), s.firstHalfKickoff(), s.rngState());
                var a = Policies.create("STATIC:" + plan, PairedRunner.policySeed(fixture, true));
                var b = Policies.create("STATIC:" + plan, PairedRunner.policySeed(fixture, false));
                var m = MatchRunner.play(s, sideOfA == TeamId.BLUE ? PerTeam.of(a, b) : PerTeam.of(b, a), config);
                int ga = m.finalState().score().get(sideOfA);
                int gb = m.finalState().score().get(sideOfA.opponent());
                sum += ga > gb ? 1 : ga == gb ? 0.5 : 0;
            }
            units[pair] = sum / 2;
        });
        return Estimate.of(units);
    }

    private static OutfieldAttributes pace(OutfieldAttributes o) {
        return new OutfieldAttributes(Math.min(99, o.pace() + 10), o.passing(), o.ballControl(), o.finishing(), o.defending(), o.stamina(), o.heading());
    }

    private static OutfieldAttributes passing(OutfieldAttributes o) {
        return new OutfieldAttributes(o.pace(), Math.min(99, o.passing() + 10), o.ballControl(), o.finishing(), o.defending(), o.stamina(), o.heading());
    }

    static void run(Path dir, String suite, String header, int pairs, long seed, Map<String, EngineBalanceConfig> variants)
            throws IOException {
        Map<String, Map<String, String>> table = new LinkedHashMap<>();
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, EngineBalanceConfig> v : variants.entrySet()) {
            EngineBalanceConfig config = v.getValue();
            Map<String, String> col = new LinkedHashMap<>();
            Map<String, Double> raw = new LinkedHashMap<>();
            long start = System.nanoTime();

            double[] r = Realism.quick(100, seed, config);
            col.put("Goals / shots / pass completion (mirrored defaults)", String.format(Locale.ROOT, "%.2f / %.1f / %.1f%%", r[0], r[1], 100 * r[2]));
            raw.put("goals", r[0]);
            raw.put("shots", r[1]);
            raw.put("completion", r[2]);

            int[] count = new int[1];
            List<Investigation.Loss> losses = Investigation.traceAll(pairs, seed, config, count);
            double teamMatches = 2.0 * count[0];
            col.put("Turnovers per team per match (traced D-M / M-M plans)", String.format(Locale.ROOT, "%.1f", losses.size() / teamMatches));
            raw.put("turnovers", losses.size() / teamMatches);
            double[] regainQ = new double[4];
            for (Investigation.Loss l : losses) regainQ[3 - l.quarter()]++;
            col.put("Balls won back by quarter, own goal → theirs", String.format(Locale.ROOT, "%.0f / %.0f / %.0f / %.0f%%",
                    100 * regainQ[0] / losses.size(), 100 * regainQ[1] / losses.size(), 100 * regainQ[2] / losses.size(), 100 * regainQ[3] / losses.size()));
            for (int q = 0; q < 4; q++) raw.put("regainQ" + q, regainQ[q] / losses.size());
            List<Investigation.Loss> failed = losses.stream().filter(l -> l.loserOrder().equals("COUNTER") && l.inWindow()).toList();
            List<Investigation.Loss> ordinary = losses.stream().filter(l -> !l.inWindow()).toList();
            for (int q = 1; q <= 2; q++) {
                int quarter = q;
                double f = xg(failed.stream().filter(l -> l.quarter() == quarter).toList());
                double o = xg(ordinary.stream().filter(l -> l.quarter() == quarter).toList());
                col.put("xG conceded per 100 losses, quarter " + (q + 1) + ": failed counter / ordinary", String.format(Locale.ROOT, "%.2f / %.2f", f, o));
                raw.put("failedXgQ" + (q + 1), f);
                raw.put("ordinaryXgQ" + (q + 1), o);
            }
            List<Investigation.Loss> exposedFailed = failed.stream().filter(l -> l.goalSide0() < 8).toList();
            int[] rec = exposedFailed.stream().filter(l -> l.recoverySeconds() >= 0).mapToInt(Investigation.Loss::recoverySeconds).sorted().toArray();
            double notRec = exposedFailed.isEmpty() ? 0 : exposedFailed.stream().filter(l -> l.recoverySeconds() < 0 && !l.regainedFirst()).count()
                    / (double) exposedFailed.size();
            col.put("Failed counters: exposed (< 8 goal-side) / median s to recover / not recovered in 30 s", String.format(Locale.ROOT,
                    "%.0f%% / %s / %.0f%%", failed.isEmpty() ? 0 : 100.0 * exposedFailed.size() / failed.size(), rec.length == 0 ? "–" : String.valueOf(rec[rec.length / 2]), 100 * notRec));
            raw.put("failedExposed", failed.isEmpty() ? 0 : exposedFailed.size() / (double) failed.size());
            raw.put("failedRecoveryMedian", rec.length == 0 ? -1.0 : rec[rec.length / 2]);
            raw.put("failedNotRecovered", notRec);
            List<Investigation.Loss> secureWindow = losses.stream().filter(l -> l.loserOrder().equals("SECURE") && l.inWindow()).toList();
            double deep = secureWindow.stream().filter(l -> l.quarter() == 0).count() / (double) secureWindow.size();
            col.put("Secure's losses within 12 s of winning the ball: in own deepest quarter / xG per 100",
                    String.format(Locale.ROOT, "%.1f%% / %.2f", 100 * deep, xg(secureWindow)));
            raw.put("secureDeep", deep);
            raw.put("secureWindowXg", xg(secureWindow));

            Investigation.Profile p = Investigation.PROFILES.get(0);
            List<String> bases = Investigation.allPlans().stream().filter(s -> s.endsWith(",COUNTER")).map(s -> s.substring(0, s.lastIndexOf(','))).toList();
            Estimate[] h2h = new Estimate[bases.size()];
            IntStream.range(0, bases.size()).parallel().forEach(i -> h2h[i] = Investigation.share(bases.get(i) + ",COUNTER", bases.get(i) + ",SECURE", p, pairs / 2, seed, config));
            double mean = java.util.Arrays.stream(h2h).mapToDouble(Estimate::mean).average().orElse(Double.NaN);
            long c = java.util.Arrays.stream(h2h).filter(e -> e.low() > 0.5).count();
            long sWins = java.util.Arrays.stream(h2h).filter(e -> e.high() < 0.5).count();
            col.put("Counter vs Secure (108 configurations): mean / Counter better / Secure better", String.format(Locale.ROOT, "%.3f / %d / %d", mean, c, sWins));
            raw.put("h2hMean", mean);
            raw.put("h2hCounter", (double) c);
            raw.put("h2hSecure", (double) sWins);

            for (boolean focus : new boolean[]{false, true}) {
                List<String> plans = focus ? PayoffMatrix.focusPlans() : PayoffMatrix.plans();
                PayoffMatrix.Gate g = PayoffMatrix.Gate.of(plans, PayoffMatrix.shares(plans, pairs, seed, config));
                col.put((focus ? "Focus × width" : "Build-up × block × regain") + " matrix: best worst-matchup / equilibrium plans / largest weight",
                        String.format(Locale.ROOT, "%.3f (%s) / %d / %.0f%%", g.worstBest(), g.worstBestPlan(), g.support(), 100 * g.maxWeight()));
                raw.put((focus ? "focus" : "plan") + "WorstBest", g.worstBest());
                raw.put((focus ? "focus" : "plan") + "Support", (double) g.support());
                raw.put((focus ? "focus" : "plan") + "MaxWeight", g.maxWeight());
            }

            for (String plan : List.of(Investigation.TARGET, "MIXED,MID,BALANCED,BALANCED,SECURE")) {
                Estimate pa = boosted(plan, D085Variants::pace, pairs, seed, config);
                Estimate pass = boosted(plan, D085Variants::passing, pairs, seed, config);
                String code = PayoffMatrix.shortName(plan);
                col.put("+10 pace / +10 passing for one side, both on " + code, pa.format(3) + " / " + pass.format(3));
                raw.put("pace" + code, pa.mean());
                raw.put("passing" + code, pass.mean());
            }
            table.put(v.getKey(), col);
            json.append(first ? "" : ",").append('"').append(v.getKey()).append("\": {");
            boolean f2 = true;
            for (Map.Entry<String, Double> e : raw.entrySet()) {
                json.append(f2 ? "" : ",").append(String.format(Locale.ROOT, "\"%s\": %.5f", e.getKey(), e.getValue()));
                f2 = false;
            }
            json.append('}');
            first = false;
            System.out.printf(Locale.ROOT, "%s %-19s done in %.0fs%n", suite, v.getKey(), (System.nanoTime() - start) / 1e9);
        }
        json.append('}');
        StringBuilder md = new StringBuilder("# Suite `" + suite + "`\n\n").append(header).append(String.format(Locale.ROOT,
                "\n\n%d variants on the same seeds. Baseline switches D-085 to D-088 off, which reproduces balance-0.7.0 exactly. "
                        + "%d pairs for traces, matrices and attribute tests, %d for each Counter-vs-Secure pairing, 300 matches for realism. "
                        + "Fixed plans, never bots.\n\n| Measure |", variants.size(), pairs, pairs / 2));
        for (String name : table.keySet()) md.append(' ').append(name).append(" |");
        md.append("\n|---|").append("---|".repeat(table.size())).append('\n');
        for (String measure : table.values().iterator().next().keySet()) {
            md.append("| ").append(measure).append(" |");
            for (Map<String, String> col : table.values()) md.append(' ').append(col.get(measure)).append(" |");
            md.append('\n');
        }
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("summary.md"), md.toString(), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("data.json"), json.toString(), StandardCharsets.UTF_8);
        System.out.println(md);
    }

    /** Realism for each D-085 component on its own and at other strengths: which part moves goals, and how much. */
    static void parts(Path dir, String header, long seed, EngineBalanceConfig both) throws IOException {
        EngineBalanceConfig off = variants(both).get("Baseline");
        Map<String, EngineBalanceConfig> c = new LinkedHashMap<>();
        c.put("Baseline", off);
        for (double w : new double[]{0.4, 0.7}) c.put("Beaten defenders count × " + w + " only", Configs.with(off, "transitions.chaseWeight", w));
        for (double k : new double[]{0.15, 0.3}) c.put("Outnumbering " + k + " per player only", Configs.with(off, "transitions.perPlayer", k));
        c.put("Both overload parts (0.4, 0.3)", variants(both).get("Overload only"));
        StringBuilder md = new StringBuilder("# Suite `d085-parts`\n\n").append(header)
                .append("\n\n300 mirrored matches each (defaults plan, three squads), same seeds.\n\n| Variant | Goals | Shots | Chance quality per shot | Pass completion |\n|---|---:|---:|---:|---:|\n");
        for (Map.Entry<String, EngineBalanceConfig> e : c.entrySet()) {
            double[] r = Realism.quick(100, seed, e.getValue());
            md.append(String.format(Locale.ROOT, "| %s | %.2f | %.1f | %.3f | %.1f%% |\n", e.getKey(), r[0], r[1], r[0] / r[1], 100 * r[2]));
        }
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("summary.md"), md.toString(), StandardCharsets.UTF_8);
        System.out.println(md);
    }

    /** Quick realism for each variant (300 mirrored matches): does a mechanic inflate or deflate scoring? */
    static void realism(Path dir, String header, long seed, Map<String, EngineBalanceConfig> variants) throws IOException {
        StringBuilder md = new StringBuilder("# Suite `d086-realism`\n\n").append(header)
                .append("\n\n300 mirrored matches each (defaults plan, three squads), same seeds.\n\n| Variant | Goals | Shots | Chance quality per shot | Pass completion |\n|---|---:|---:|---:|---:|\n");
        for (Map.Entry<String, EngineBalanceConfig> e : variants.entrySet()) {
            double[] r = Realism.quick(100, seed, e.getValue());
            md.append(String.format(Locale.ROOT, "| %s | %.2f | %.1f | %.3f | %.1f%% |\n", e.getKey(), r[0], r[1], r[0] / r[1], 100 * r[2]));
        }
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("summary.md"), md.toString(), StandardCharsets.UTF_8);
        System.out.println(md);
    }

    private static double xg(List<Investigation.Loss> s) {
        return s.isEmpty() ? 0 : 100 * s.stream().mapToDouble(Investigation.Loss::chanceQuality).sum() / s.size();
    }
}
