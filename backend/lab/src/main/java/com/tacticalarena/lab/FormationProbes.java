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
 * Why do 3-5-2 and the 4-4-2 diamond win so often (reports/week4/FORMATIONS_0.7.3.md)? Each matchup is replayed with
 * one mechanic switched off at a time: the wing-back drop, strikers held high as outlets, the D-085 local-numbers
 * edge, and wingers pulled inside. PASSIVE vs PASSIVE, BALANCED squads, mirrored seeds. Measurement only: no default
 * changes (CLAUDE.md: judge on mirrored PASSIVE games and single-control sweeps).
 */
final class FormationProbes {
    private FormationProbes() {
    }

    static List<Matchup> matchups() {
        Archetype b = Archetype.BALANCED;
        return List.of(
                Matchup.of("PASSIVE", b, FormationId.F_3_5_2, "PASSIVE", b, FormationId.F_4_4_2),
                Matchup.of("PASSIVE", b, FormationId.F_3_5_2, "PASSIVE", b, FormationId.F_4_3_3),
                Matchup.of("PASSIVE", b, FormationId.F_4_1_2_1_2, "PASSIVE", b, FormationId.F_4_3_3),
                Matchup.of("PASSIVE", b, FormationId.F_4_1_2_1_2, "PASSIVE", b, FormationId.F_4_2_3_1),
                Matchup.of("PASSIVE", b, FormationId.F_4_1_4_1, "PASSIVE", b, FormationId.F_4_3_3));
    }

    /** One control off at a time; every other coefficient stays at its default. */
    static Map<String, EngineBalanceConfig> variants(EngineBalanceConfig c) {
        Map<String, EngineBalanceConfig> v = new LinkedHashMap<>();
        v.put("base", c);
        v.put("no wing-back drop", Configs.with(c, "shape.wingBackDrop", 0));
        v.put("strikers drop with the block", Configs.with(c, "movement.outletMinX", 0));
        v.put("no local-numbers edge", Configs.with(c, "transitions.perPlayer", 0));
        v.put("wingers stay wide", Configs.with(c, "movement.wingerInsidePull", 0));
        return v;
    }

    static void run(Path dir, String header, int pairs, long seed, EngineBalanceConfig config) throws IOException {
        Files.createDirectories(dir);
        Map<String, EngineBalanceConfig> variants = variants(config);
        List<Matchup> matchups = matchups();
        Map<String, Map<String, MatchupSummary>> results = new LinkedHashMap<>();
        for (Matchup m : matchups) {
            Map<String, MatchupSummary> row = new LinkedHashMap<>();
            for (Map.Entry<String, EngineBalanceConfig> v : variants.entrySet()) {
                List<GameRow> rows = PairedRunner.run("formation-probes", m, pairs, seed, v.getValue(), (match, side) -> 0)
                        .stream().map(PairedRunner.Game::row).toList();
                row.put(v.getKey(), MatchupSummary.of(m, rows));
            }
            results.put(m.id(), row);
        }
        StringBuilder md = new StringBuilder("# Suite `formation-probes`\n\n").append(header).append("\n\n")
                .append("Points share of the first formation (wins + half the draws) with a 95% interval over pairs, and the change from")
                .append(" `base`. Each column switches off one control; everything else is the default.\n\n");
        List<String> names = new ArrayList<>(variants.keySet());
        md.append("| Matchup (A vs B) | ").append(String.join(" | ", names)).append(" |\n|---|");
        for (int i = 0; i < names.size(); i++) md.append("---|");
        md.append('\n');
        for (Map.Entry<String, Map<String, MatchupSummary>> r : results.entrySet()) {
            double base = r.getValue().get("base").pointsShareA().mean();
            md.append("| ").append(r.getKey().replace("PASSIVE/BALANCED/", "")).append(" |");
            for (String name : names) {
                Estimate e = r.getValue().get(name).pointsShareA();
                md.append(' ').append(e.format(3));
                if (!name.equals("base")) md.append(String.format(Locale.ROOT, " (%+.3f)", e.mean() - base));
                md.append(" |");
            }
            md.append('\n');
        }
        md.append("\nShots for / against A per game:\n\n| Matchup | ").append(String.join(" | ", names)).append(" |\n|---|");
        for (int i = 0; i < names.size(); i++) md.append("---|");
        md.append('\n');
        for (Map.Entry<String, Map<String, MatchupSummary>> r : results.entrySet()) {
            md.append("| ").append(r.getKey().replace("PASSIVE/BALANCED/", "")).append(" |");
            for (String name : names) {
                MatchupSummary s = r.getValue().get(name);
                md.append(String.format(Locale.ROOT, " %.1f / %.1f |", s.shotsForA().mean(), s.shotsAgainstA().mean()));
            }
            md.append('\n');
        }
        Files.writeString(dir.resolve("summary.md"), md.toString(), StandardCharsets.UTF_8);
        StringBuilder json = new StringBuilder("{\"header\": \"").append(header.replace("\"", "\\\"")).append("\", \"results\": {");
        boolean firstRow = true;
        for (Map.Entry<String, Map<String, MatchupSummary>> r : results.entrySet()) {
            json.append(firstRow ? "" : ", ").append('"').append(r.getKey()).append("\": {");
            firstRow = false;
            boolean first = true;
            for (Map.Entry<String, MatchupSummary> v : r.getValue().entrySet()) {
                MatchupSummary s = v.getValue();
                json.append(first ? "" : ", ").append('"').append(v.getKey()).append("\": {\"pointsShareA\": ").append(s.pointsShareA().json())
                        .append(", \"goalDiffA\": ").append(s.goalDiffA().json()).append(", \"shotsForA\": ").append(s.shotsForA().json())
                        .append(", \"shotsAgainstA\": ").append(s.shotsAgainstA().json()).append('}');
                first = false;
            }
            json.append('}');
        }
        Files.writeString(dir.resolve("summary.json"), json.append("}}").toString(), StandardCharsets.UTF_8);
    }
}
