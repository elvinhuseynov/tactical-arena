package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.FormationId;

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
import java.util.function.ToDoubleFunction;

/**
 * Suite {@code lanes}: does width pay? Every pairing of the formations suite (PASSIVE vs PASSIVE, BALANCED squads,
 * side-swapped pairs) with {@link LaneMetrics} recorded for both sides, pooled per formation: where it has the ball,
 * who receives it there, how pressed the carrier is, what each lane leads to, how often wide options are offered and
 * taken, and the same for its opponents. Measurement only.
 */
final class LaneSuite {
    private LaneSuite() {
    }

    /** One pair (two side-swapped games) seen from one formation: its side's totals and its opponent's. */
    private record Unit(Map<String, Double> own, Map<String, Double> against) {
    }

    private record Both(Map<String, Double> a, Map<String, Double> b) {
    }

    static void run(Path dir, String header, int pairs, long seed, EngineBalanceConfig config) throws IOException {
        Files.createDirectories(dir);
        Map<FormationId, List<Unit>> units = new EnumMap<>(FormationId.class);
        Map<String, List<Unit>> focus = new LinkedHashMap<>();
        List<String> focusIds = List.of("F_3_5_2 vs F_4_3_3", "F_4_1_2_1_2 vs F_4_2_3_1");
        for (Matchup m : Lab.matchups("formations")) {
            List<PairedRunner.Game<Both>> games = PairedRunner.run("lanes", m, pairs, seed, config,
                    (match, sideOfA) -> new Both(LaneMetrics.of(match, sideOfA), LaneMetrics.of(match, sideOfA.opponent())));
            for (int p = 0; p < pairs; p++) {
                Both g1 = games.get(2 * p).metrics();
                Both g2 = games.get(2 * p + 1).metrics();
                Map<String, Double> a = sum(g1.a(), g2.a());
                Map<String, Double> b = sum(g1.b(), g2.b());
                units.computeIfAbsent(m.formationA(), k -> new ArrayList<>()).add(new Unit(a, b));
                units.computeIfAbsent(m.formationB(), k -> new ArrayList<>()).add(new Unit(b, a));
                String id = m.formationA().name() + " vs " + m.formationB().name();
                String reverse = m.formationB().name() + " vs " + m.formationA().name();
                if (focusIds.contains(id) || focusIds.contains(reverse)) {
                    focus.computeIfAbsent(m.formationA().label() + " (vs " + m.formationB().label() + ")", k -> new ArrayList<>()).add(new Unit(a, b));
                    focus.computeIfAbsent(m.formationB().label() + " (vs " + m.formationA().label() + ")", k -> new ArrayList<>()).add(new Unit(b, a));
                }
            }
        }
        List<FormationId> order = new ArrayList<>(units.keySet());
        Map<FormationId, Double> share = new HashMap<>();
        for (FormationId f : order) share.put(f, est(units.get(f), u -> per(u.own(), "points") / 2).mean());
        order.sort(Comparator.comparing(share::get).reversed());
        Map<String, List<Unit>> rows = new LinkedHashMap<>();
        for (FormationId f : order) rows.put(f.label(), units.get(f));
        List<Unit> all = new ArrayList<>();
        for (List<Unit> u : units.values()) all.addAll(u);
        rows.put("all", all);

        StringBuilder md = new StringBuilder("# Suite `lanes`\n\n").append(header).append("\n\n")
                .append("Every pairing of the formations suite (36, PASSIVE vs PASSIVE, BALANCED squads, side-swapped pairs), pooled per")
                .append(" formation over its 8 opponents; `all` pools every side. Lanes in the side's own frame: **wide** = y below 2000 or above")
                .append(" 8000, **half** = the half-spaces (2000–4000, 6000–8000), **centre** = 4000–6000; the final third starts at x 7400.")
                .append(" Open play only (set pieces, clearances and kicks to touch left out). Values are means over pairs with a 95% interval")
                .append(" where shown; per-game counts are per match.\n\n");
        Map<String, List<Col>> tables = tables();
        for (Map.Entry<String, List<Col>> t : tables.entrySet()) table(md, t.getKey(), t.getValue(), rows);
        md.append("## Two matchups, both sides\n\n");
        table(md, "Final-third time share and chance value per 100 receptions, by lane", List.of(
                share("ft wide", "time.wide.final third", FT), share("ft half", "time.half.final third", FT), share("ft centre", "time.centre.final third", FT),
                value("value wide", "wide"), value("value half", "half"), value("value centre", "centre"),
                own("shots/game", u -> (per(u, "shots.wide") + per(u, "shots.half") + per(u, "shots.centre")) / 2, 1),
                own("points", u -> per(u, "points") / 2, 3)), focus);
        Files.writeString(dir.resolve("summary.md"), md.toString(), StandardCharsets.UTF_8);

        StringBuilder json = new StringBuilder("{\"header\": \"").append(header.replace("\"", "\\\"")).append("\", \"rows\": {");
        boolean firstRow = true;
        Map<String, List<Unit>> everything = new LinkedHashMap<>(rows);
        everything.putAll(focus);
        for (Map.Entry<String, List<Unit>> r : everything.entrySet()) {
            json.append(firstRow ? "" : ", ").append('"').append(r.getKey()).append("\": {");
            firstRow = false;
            boolean first = true;
            for (List<Col> cols : tables.values()) {
                for (Col c : cols) {
                    json.append(first ? "" : ", ").append('"').append(c.name()).append("\": ").append(est(r.getValue(), c.f()).json());
                    first = false;
                }
            }
            json.append('}');
        }
        Files.writeString(dir.resolve("summary.json"), json.append("}}").toString(), StandardCharsets.UTF_8);
        System.out.println(md);
    }

    private record Col(String name, ToDoubleFunction<Unit> f, int decimals, boolean interval) {
    }

    private static final String[] FT = {"time.wide.final third", "time.half.final third", "time.centre.final third"};

    private static Map<String, List<Col>> tables() {
        Map<String, List<Col>> t = new LinkedHashMap<>();
        List<Col> where = new ArrayList<>();
        where.add(own("points share", u -> per(u, "points") / 2, 3, true));
        where.add(new Col("possession", u -> per(u.own(), "possessionSeconds")
                / (per(u.own(), "possessionSeconds") + per(u.against(), "possessionSeconds")), 3, false));
        for (String l : LaneMetrics.LANES) where.add(new Col("time " + l, u -> laneTime(u.own(), l) / per(u.own(), "possessionSeconds"), 3, false));
        for (String l : LaneMetrics.LANES) where.add(share("final third " + l, "time." + l + ".final third", FT));
        where.add(new Col("final-third share", u -> (per(u.own(), FT[0]) + per(u.own(), FT[1]) + per(u.own(), FT[2])) / per(u.own(), "possessionSeconds"), 3, false));
        t.put("Where the ball is: share of the side's possession time by lane, and of its final-third time by lane", where);

        List<Col> who = new ArrayList<>();
        for (String l : LaneMetrics.LANES) who.add(own("rec " + l, u -> per(u, "rec." + l) / 2, 1));
        for (String l : LaneMetrics.LANES) who.add(own("ft rec " + l, u -> per(u, "rec." + l + ".final third") / 2, 1));
        for (String g : LaneMetrics.GROUPS) who.add(new Col("wide rec by " + g, u -> per(u.own(), "rec.wide." + g) / per(u.own(), "rec.wide"), 2, false));
        t.put("Who receives: receptions per game by lane (all, and in the final third), and who receives in the wide lanes", who);

        List<Col> press = new ArrayList<>();
        for (String l : LaneMetrics.LANES) press.add(new Col("carrier pressure " + l, u -> per(u.own(), "pressure." + l) / per(u.own(), "actions." + l), 3, true));
        for (String l : LaneMetrics.LANES) press.add(new Col("receiver pressure " + l, u -> per(u.own(), "recPressure." + l) / per(u.own(), "rec." + l), 3, false));
        for (String l : LaneMetrics.LANES) press.add(new Col("pass completion from " + l, u -> per(u.own(), "passesDone." + l) / per(u.own(), "passes." + l), 3, false));
        for (String l : LaneMetrics.LANES) press.add(new Col("completion without crosses from " + l, u -> per(u.own(), "groundPassesDone." + l) / per(u.own(), "groundPasses." + l), 3, false));
        for (String l : LaneMetrics.LANES) press.add(own("losses/game in " + l, x -> per(x, "lost." + l) / 2, 1));
        for (String l : LaneMetrics.LANES) press.add(new Col("carry success " + l, u -> per(u.own(), "dribblesDone." + l) / per(u.own(), "dribbles." + l), 3, false));
        t.put("Pressure: mean pressure on the carrier when he passes or carries (0 = free, about 1 = tightly pressed, sums can exceed 1), on the receiver, and success, by lane", press);

        List<Col> value = new ArrayList<>();
        for (String l : LaneMetrics.LANES) value.add(value("value per 100 rec " + l, l));
        value.add(own("value with no reception", u -> per(u, "chainValue.none") / 2, 3));
        for (String l : LaneMetrics.LANES) value.add(new Col("value per 100 passes from " + l,
                u -> 100 * per(u.own(), "assistValue." + l) / per(u.own(), "passesDoneFrom." + l), 2, true));
        for (String l : LaneMetrics.LANES) value.add(own("shots from " + l, u -> per(u, "shots." + l) / 2, 2));
        for (String l : LaneMetrics.LANES) value.add(new Col("quality per shot " + l, u -> per(u.own(), "shotQuality." + l) / per(u.own(), "shots." + l), 3, false));
        t.put("What each lane leads to: chance quality of the side's shots credited to the lane of its last reception before the shot, per 100 receptions there, and to the lane the last pass was played from, per 100 completed passes from there (so a cross from the wing counts for the wing); shots per game and quality by where they were taken", value);

        List<Col> width = new ArrayList<>();
        width.add(own("crosses/game", u -> per(u, "crosses") / 2, 2));
        width.add(new Col("cross completion", u -> per(u.own(), "crossesDone") / per(u.own(), "crosses"), 3, false));
        width.add(own("value after crosses/game", u -> per(u, "crossShotValue") / 2, 3));
        width.add(own("cut-backs/game", u -> per(u, "cutbacks") / 2, 2));
        width.add(own("switches/game", u -> per(u, "switches") / 2, 2));
        width.add(new Col("switch completion", u -> per(u.own(), "switchesDone") / per(u.own(), "switches"), 3, false));
        for (String k : LaneMetrics.WIDE_OPTIONS) {
            width.add(new Col(k + " offered per decision", u -> per(u.own(), "offered." + k) / per(u.own(), "decisions"), 3, false));
            width.add(new Col(k + " chosen when offered", u -> per(u.own(), "chosen." + k) / per(u.own(), "offered." + k), 3, false));
        }
        t.put("Width in use: crosses, cut-backs and switches (|Δy| ≥ 4000) per game; how often the decision model offers each wide option and picks it when offered (private audit, read after full time)", width);

        List<Col> against = new ArrayList<>();
        for (String l : LaneMetrics.LANES) against.add(new Col("opp ft time " + l, u -> per(u.against(), "time." + l + ".final third")
                / (per(u.against(), FT[0]) + per(u.against(), FT[1]) + per(u.against(), FT[2])), 3, false));
        for (String l : LaneMetrics.LANES) against.add(new Col("opp value per 100 rec " + l,
                u -> 100 * per(u.against(), "chainValue." + l) / per(u.against(), "rec." + l), 2, false));
        for (String l : LaneMetrics.LANES) against.add(new Col("opp carrier pressure " + l, u -> per(u.against(), "pressure." + l) / per(u.against(), "actions." + l), 3, false));
        against.add(new Col("opp shots/game", u -> (per(u.against(), "shots.wide") + per(u.against(), "shots.half") + per(u.against(), "shots.centre")) / 2, 2, true));
        t.put("Against it: where its opponents have the ball in the final third, what their lanes lead to, and how hard it presses them there", against);
        return t;
    }

    private static Col own(String name, ToDoubleFunction<Map<String, Double>> f, int decimals) {
        return own(name, f, decimals, false);
    }

    private static Col own(String name, ToDoubleFunction<Map<String, Double>> f, int decimals, boolean interval) {
        return new Col(name, u -> f.applyAsDouble(u.own()), decimals, interval);
    }

    /** Share of the side's final-third time in one lane. */
    private static Col share(String name, String key, String[] all) {
        return new Col(name, u -> {
            double total = 0;
            for (String k : all) total += per(u.own(), k);
            return per(u.own(), key) / total;
        }, 3, false);
    }

    private static Col value(String name, String lane) {
        return new Col(name, u -> 100 * per(u.own(), "chainValue." + lane) / per(u.own(), "rec." + lane), 2, true);
    }

    private static double laneTime(Map<String, Double> m, String lane) {
        double s = 0;
        for (String b : LaneMetrics.BANDS) s += per(m, "time." + lane + "." + b);
        return s;
    }

    private static double per(Map<String, Double> m, String k) {
        return m.getOrDefault(k, 0.0);
    }

    private static Map<String, Double> sum(Map<String, Double> x, Map<String, Double> y) {
        Map<String, Double> s = new HashMap<>(x);
        y.forEach((k, v) -> s.merge(k, v, Double::sum));
        return s;
    }

    private static Estimate est(List<Unit> units, ToDoubleFunction<Unit> f) {
        double[] v = units.stream().mapToDouble(f).filter(Double::isFinite).toArray();
        return Estimate.of(v);
    }

    private static void table(StringBuilder md, String title, List<Col> cols, Map<String, List<Unit>> rows) {
        md.append("## ").append(title).append("\n\n| Formation |");
        for (Col c : cols) md.append(' ').append(c.name()).append(" |");
        md.append("\n|---|");
        for (int i = 0; i < cols.size(); i++) md.append("---:|");
        md.append('\n');
        for (Map.Entry<String, List<Unit>> r : rows.entrySet()) {
            md.append("| ").append(r.getKey()).append(" |");
            for (Col c : cols) {
                Estimate e = est(r.getValue(), c.f());
                md.append(' ').append(c.interval() ? e.format(c.decimals())
                        : String.format(Locale.ROOT, "%." + c.decimals() + "f", e.mean())).append(" |");
            }
            md.append('\n');
        }
        md.append('\n');
    }
}
