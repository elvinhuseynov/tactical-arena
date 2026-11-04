package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.model.TeamTactics.AfterRegain;
import com.tacticalarena.engine.model.TeamTactics.AttackFocus;
import com.tacticalarena.engine.model.TeamTactics.BuildUp;
import com.tacticalarena.engine.model.TeamTactics.DefensivePosture;
import com.tacticalarena.engine.model.TeamTactics.DefensiveWidth;
import com.tacticalarena.engine.policy.Policies;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.function.UnaryOperator;

/**
 * Week 3 batch runner (TA-016/017/019). Every suite is reproducible from its name, pair count, base seed and
 * the config hash recorded in each output row.
 *
 * <pre>
 * ./gradlew :lab:run --args="all --pairs 500"
 * ./gradlew :lab:run --args="policies --pairs 1000 --base-seed 1000001 --out reports/week3/holdout"
 * </pre>
 */
public final class Lab {
    static final List<String> SUITES = List.of("side-bias", "squads", "formations", "policies", "policies-holdout", "sweep", "matrix", "matrix-focus", "realism", "marking", "scales", "gate");
    static final long HOLDOUT_SEED = 1_000_001;

    private Lab() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length == 0) throw new IllegalArgumentException("Usage: <suite|all|tune> [--pairs N] [--base-seed S] [--out DIR] [--matrix-pairs N] [--passes N] [--confirm-pairs N]; suites " + SUITES + ", on request: tune, answers, regain-h2h, transitions, formation-probes, lanes, d085, d085-parts, d086, d086-realism, validate216");
        String which = args[0];
        int pairs = 500;
        long baseSeed = 1;
        int matrixPairs = 30;
        int passes = 2;
        int confirmPairs = 400;
        Path out = Path.of("reports/week3");
        for (int i = 1; i + 1 < args.length; i += 2) {
            switch (args[i]) {
                case "--pairs" -> pairs = Integer.parseInt(args[i + 1]);
                case "--base-seed" -> baseSeed = Long.parseLong(args[i + 1]);
                case "--out" -> out = Path.of(args[i + 1]);
                case "--matrix-pairs" -> matrixPairs = Integer.parseInt(args[i + 1]);
                case "--passes" -> passes = Integer.parseInt(args[i + 1]);
                case "--confirm-pairs" -> confirmPairs = Integer.parseInt(args[i + 1]);
                default -> throw new IllegalArgumentException("Unknown option " + args[i]);
            }
        }
        EngineBalanceConfig config = EngineBalanceConfig.defaults();
        boolean failed = false;
        // `tune` is a search, not a report, so `all` leaves it out.
        for (String suite : which.equals("all") ? SUITES : List.of(which)) {
            long start = System.nanoTime();
            long seed = suite.equals("policies-holdout") ? HOLDOUT_SEED : baseSeed;
            String sample = suite.equals("realism") ? pairs + " matches per squad" : pairs + " pairs per matchup";
            String header = String.format(Locale.ROOT, "engine `%s`, balance `%s`, config hash `%s`, %s, base seed %d.",
                    Squads.ENGINE_VERSION, config.version(), config.hash().substring(0, 16), sample, seed);
            if (suite.equals("sweep")) runSweep(out.resolve(suite), header, pairs, seed, config);
            else if (suite.equals("tune")) Tuner.run(out.resolve(suite), header, pairs, matrixPairs, passes, seed, config);
            else if (suite.equals("answers")) Investigation.answers(out.resolve(suite), header, pairs, confirmPairs, seed, HOLDOUT_SEED, config);
            else if (suite.equals("regain-h2h")) Investigation.regainHeadToHead(out.resolve(suite), header, pairs, seed, config);
            else if (suite.equals("validate216")) Validation216.run(out.resolve(suite), header, pairs, confirmPairs, config);
            else if (suite.equals("d085-parts")) D085Variants.parts(out.resolve(suite), header, seed, config);
            else if (suite.equals("d085")) D085Variants.run(out.resolve(suite), suite, header, pairs, seed, D085Variants.variants(config));
            else if (suite.equals("d086")) D085Variants.run(out.resolve(suite), suite, header, pairs, seed, D085Variants.stages(config));
            else if (suite.equals("d086-realism")) D085Variants.realism(out.resolve(suite), header, seed, D085Variants.stages(config));
            else if (suite.equals("transitions-baseline")) Investigation.transitions(out.resolve(suite), header, pairs, seed,
                    D085Variants.off(config, "overload", "p1", "p2", "p3"));
            else if (suite.equals("transitions")) Investigation.transitions(out.resolve(suite), header, pairs, seed, config);
            else if (suite.equals("formation-probes")) FormationProbes.run(out.resolve(suite), header, pairs, seed, config);
            else if (suite.equals("lanes")) LaneSuite.run(out.resolve(suite), header, pairs, seed, config);
            else if (suite.equals("gate")) failed |= !BalanceGate.run(out.resolve(suite), header, pairs, seed, HOLDOUT_SEED, config);
            else if (suite.equals("matrix")) PayoffMatrix.run(out.resolve(suite), suite, PayoffMatrix.plans(), header, pairs, seed, config);
            else if (suite.equals("realism")) Realism.run(out.resolve(suite), header, pairs, seed, config);
            else if (suite.equals("scales")) Scales.run(out.resolve(suite), header, pairs, seed, config);
            else if (suite.equals("matrix-focus")) PayoffMatrix.run(out.resolve(suite), suite, PayoffMatrix.focusPlans(), header, pairs, seed, config);
            else runSuite(suite, matchups(suite), out.resolve(suite), header, pairs, seed, config);
            System.out.printf(Locale.ROOT, "%-17s done in %.1fs -> %s%n", suite, (System.nanoTime() - start) / 1e9, out.resolve(suite));
        }
        if (failed) System.exit(1);
    }

    static List<Matchup> matchups(String suite) {
        Archetype b = Archetype.BALANCED;
        FormationId f433 = FormationId.F_4_3_3;
        List<Matchup> list = new ArrayList<>();
        switch (suite) {
            case "side-bias" -> {
                for (Archetype a : Archetype.values()) list.add(Matchup.of("PASSIVE", a, f433, "PASSIVE", a, f433));
                list.add(Matchup.of("RANDOM", b, f433, "RANDOM", b, f433));
            }
            case "squads" -> {
                list.add(Matchup.of("PASSIVE", b, f433, "PASSIVE", Archetype.POSSESSION, f433));
                list.add(Matchup.of("PASSIVE", b, f433, "PASSIVE", Archetype.COUNTER, f433));
                list.add(Matchup.of("PASSIVE", Archetype.POSSESSION, f433, "PASSIVE", Archetype.COUNTER, f433));
            }
            case "formations" -> {
                FormationId[] fs = FormationId.values();
                for (int i = 0; i < fs.length; i++) {
                    for (int j = i + 1; j < fs.length; j++) list.add(Matchup.of("PASSIVE", b, fs[i], "PASSIVE", b, fs[j]));
                }
            }
            case "policies" -> {
                List<String> p = Policies.NAMES;
                for (int i = 0; i < p.size(); i++) {
                    for (int j = i; j < p.size(); j++) list.add(Matchup.of(p.get(j), b, f433, p.get(i), b, f433));
                }
            }
            case "policies-holdout" -> {
                // Unseen seeds and unseen, asymmetric squad/formation combinations; each assignment both ways.
                List<String> p = Policies.NAMES;
                for (int i = 0; i < p.size(); i++) {
                    for (int j = i + 1; j < p.size(); j++) {
                        list.add(Matchup.of(p.get(j), Archetype.POSSESSION, FormationId.F_4_2_3_1, p.get(i), Archetype.COUNTER, FormationId.F_4_4_2));
                        list.add(Matchup.of(p.get(j), Archetype.COUNTER, FormationId.F_4_4_2, p.get(i), Archetype.POSSESSION, FormationId.F_4_2_3_1));
                    }
                }
            }
            case "marking" -> {
                // D-077: man-marking each opposing striker, next to the same matchup without marking, so the cost of
                // the order itself is the difference. Strikers by slot: 4-3-3 #10, 4-4-2 #10 and #11, 4-2-3-1 #11.
                Map<FormationId, List<Integer>> strikers = new java.util.LinkedHashMap<>();
                strikers.put(FormationId.F_4_3_3, List.of(10));
                strikers.put(FormationId.F_4_4_2, List.of(10, 11));
                strikers.put(FormationId.F_4_2_3_1, List.of(11));
                for (String opponent : List.of("PASSIVE", "COUNTER")) {
                    for (Map.Entry<FormationId, List<Integer>> e : strikers.entrySet()) {
                        list.add(Matchup.adjusted("PASSIVE", b, f433, opponent, b, e.getKey(), "NONE", (o, side) -> o));
                        for (int n : e.getValue()) list.add(Matchup.adjusted("PASSIVE", b, f433, opponent, b, e.getKey(),
                                "MARK_" + n, mark(Archetype.BALANCED, n)));
                    }
                }
                // The owner's 2026-10-28 match: SHORT/HIGH/CENTRE in 4-2-3-1 marking a 4-4-2 striker, vs the COUNTER bot.
                String plan = "STATIC:SHORT,HIGH,CENTER,BALANCED,SECURE";
                list.add(Matchup.adjusted(plan, Archetype.POSSESSION, FormationId.F_4_2_3_1, "COUNTER", Archetype.COUNTER,
                        FormationId.F_4_4_2, "NONE", (o, side) -> o));
                list.add(Matchup.adjusted(plan, Archetype.POSSESSION, FormationId.F_4_2_3_1, "COUNTER", Archetype.COUNTER,
                        FormationId.F_4_4_2, "MARK_10", mark(Archetype.COUNTER, 10)));
            }
            default -> throw new IllegalArgumentException("Unknown suite " + suite + "; expected " + SUITES);
        }
        return list;
    }

    private static BiFunction<ManagerOrders, TeamId, ManagerOrders> mark(Archetype opponentSquad, int slotNumber) {
        return (o, side) -> new ManagerOrders(o.formation(), o.tactics(),
                new TargetedOrder.MarkPlayer(side.opponent() + "-" + opponentSquad + "-" + slotNumber));
    }

    private static void runSuite(String suite, List<Matchup> matchups, Path dir, String header, int pairs, long seed,
                                 EngineBalanceConfig config) throws IOException {
        List<GameRow> all = new ArrayList<>();
        List<MatchupSummary> summaries = new ArrayList<>();
        Map<String, Map<String, Integer>> usage = new TreeMap<>();
        for (Matchup m : matchups) {
            List<PairedRunner.Game<TacticUsage.SideUsage>> games = PairedRunner.run(suite, m, pairs, seed, config, TacticUsage::of);
            List<GameRow> rows = games.stream().map(PairedRunner.Game::row).toList();
            all.addAll(rows);
            summaries.add(MatchupSummary.of(m, rows));
            if (suite.startsWith("policies")) {
                for (PairedRunner.Game<TacticUsage.SideUsage> g : games) {
                    TacticUsage.add(usage, m.policyA(), g.metrics().sideA());
                    TacticUsage.add(usage, m.policyB(), g.metrics().sideB());
                }
            }
        }
        Reports.write(dir, suite, header, all, summaries, usage, "");
    }

    // ------------------------------------------------------------------ TA-019 control sweep

    record Variant(String control, String value, BiFunction<ManagerOrders, TeamId, ManagerOrders> adjust) {
    }

    private static Variant tactic(String control, String value, UnaryOperator<TeamTactics> change) {
        return new Variant(control, value, (o, side) -> o.withTactics(change.apply(o.tactics())));
    }

    static List<Variant> variants() {
        List<Variant> v = new ArrayList<>();
        for (BuildUp x : BuildUp.values()) v.add(tactic("buildUp", x.name(), t -> new TeamTactics(x, t.defensivePosture(), t.attackFocus(), t.defensiveWidth(), t.afterRegain())));
        for (DefensivePosture x : DefensivePosture.values()) v.add(tactic("defensivePosture", x.name(), t -> new TeamTactics(t.buildUp(), x, t.attackFocus(), t.defensiveWidth(), t.afterRegain())));
        for (AttackFocus x : AttackFocus.values()) v.add(tactic("attackFocus", x.name(), t -> new TeamTactics(t.buildUp(), t.defensivePosture(), x, t.defensiveWidth(), t.afterRegain())));
        for (DefensiveWidth x : DefensiveWidth.values()) v.add(tactic("defensiveWidth", x.name(), t -> new TeamTactics(t.buildUp(), t.defensivePosture(), t.attackFocus(), x, t.afterRegain())));
        for (AfterRegain x : AfterRegain.values()) v.add(tactic("afterRegain", x.name(), t -> new TeamTactics(t.buildUp(), t.defensivePosture(), t.attackFocus(), t.defensiveWidth(), x)));
        // Opponent is BALANCED 4-3-3: slot 10 is the striker, slot 3 a centre-back.
        v.add(new Variant("targetedOrder", "NONE", (o, side) -> o));
        v.add(new Variant("targetedOrder", "MARK_STRIKER", (o, side) -> new ManagerOrders(o.formation(), o.tactics(),
                new TargetedOrder.MarkPlayer(side.opponent() + "-BALANCED-10"))));
        v.add(new Variant("targetedOrder", "TARGET_CB", (o, side) -> new ManagerOrders(o.formation(), o.tactics(),
                new TargetedOrder.TargetDefender(side.opponent() + "-BALANCED-3"))));
        return v;
    }

    private static void runSweep(Path dir, String header, int pairs, long seed, EngineBalanceConfig config) throws IOException {
        Archetype b = Archetype.BALANCED;
        FormationId f = FormationId.F_4_3_3;
        List<GameRow> all = new ArrayList<>();
        List<MatchupSummary> summaries = new ArrayList<>();
        StringBuilder md = new StringBuilder("\n## Observable consequences per control (side A, vs PASSIVE defaults)\n\n")
                .append("One control changed from the defaults, everything else equal. Mean [95% CI over pairs].\n");
        String currentControl = "";
        for (Variant variant : variants()) {
            Matchup m = Matchup.adjusted("PASSIVE", b, f, "PASSIVE", b, f, variant.control() + "=" + variant.value(), variant.adjust());
            List<PairedRunner.Game<SweepMetrics>> games = PairedRunner.run("sweep", m, pairs, seed, config, SweepMetrics::of);
            List<GameRow> rows = games.stream().map(PairedRunner.Game::row).toList();
            all.addAll(rows);
            MatchupSummary summary = MatchupSummary.of(m, rows);
            summaries.add(summary);
            if (!variant.control().equals(currentControl)) {
                currentControl = variant.control();
                md.append("\n### ").append(currentControl).append("\n\n| Value | Points share | Shots for | Shots against |");
                SweepMetrics.NAMES.forEach(n -> md.append(' ').append(n).append(" |"));
                md.append("\n|---|---|---|---|").append("---|".repeat(SweepMetrics.NAMES.size())).append('\n');
            }
            md.append("| ").append(variant.value()).append(" | ").append(summary.pointsShareA().format(3)).append(" | ")
                    .append(summary.shotsForA().format(1)).append(" | ").append(summary.shotsAgainstA().format(1)).append(" |");
            for (int i = 0; i < SweepMetrics.NAMES.size(); i++) {
                int metric = i;
                double[] units = new double[pairs];
                for (int p = 0; p < pairs; p++) {
                    units[p] = (games.get(2 * p).metrics().get(metric) + games.get(2 * p + 1).metrics().get(metric)) / 2;
                }
                md.append(' ').append(Estimate.of(units).format(metric == 5 ? 3 : 1)).append(" |");
            }
            md.append('\n');
        }
        Reports.write(dir, "sweep", header, all, summaries, Map.of(), md.toString());
    }
}
