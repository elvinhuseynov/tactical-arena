package com.tacticalarena.lab;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Writes games.csv (reproducible raw data), summary.json and summary.md for a suite. */
final class Reports {
    private Reports() {
    }

    static void write(Path dir, String suite, String header, List<GameRow> games, List<MatchupSummary> summaries,
                      Map<String, Map<String, Integer>> usage, String extraMarkdown) throws IOException {
        Files.createDirectories(dir);
        List<String> csv = new ArrayList<>();
        csv.add(GameRow.CSV_HEADER);
        games.forEach(g -> csv.add(g.csv()));
        Files.write(dir.resolve("games.csv"), csv, StandardCharsets.UTF_8);

        StringBuilder json = new StringBuilder("{\n  \"suite\": \"" + suite + "\",\n  \"header\": \"" + header + "\",\n  \"matchups\": [\n");
        for (int i = 0; i < summaries.size(); i++) json.append(summaries.get(i).json()).append(i + 1 < summaries.size() ? ",\n" : "\n");
        json.append("  ],\n  \"tacticUsage\": {");
        int p = 0;
        for (Map.Entry<String, Map<String, Integer>> e : usage.entrySet()) {
            json.append(p++ == 0 ? "\n" : ",\n").append("    \"").append(e.getKey()).append("\": {");
            int k = 0;
            for (Map.Entry<String, Integer> c : e.getValue().entrySet()) {
                json.append(k++ == 0 ? "" : ", ").append('"').append(c.getKey()).append("\": ").append(c.getValue());
            }
            json.append('}');
        }
        json.append("\n  }\n}\n");
        Files.writeString(dir.resolve("summary.json"), json.toString(), StandardCharsets.UTF_8);

        StringBuilder md = new StringBuilder("# Suite `" + suite + "`\n\n" + header + "\n\n");
        md.append("Intervals are 95% normal-approximation CIs over **pairs** (each seed played twice with sides swapped).\n\n");
        md.append("| Matchup (A vs B) | Pairs | A W/D/L | A points share | A goal diff/game | BLUE points share | Goals/game | Shots/game | Pass % | Offsides/game |\n");
        md.append("|---|---:|---|---|---|---|---:|---:|---:|---:|\n");
        for (MatchupSummary s : summaries) {
            md.append(String.format(Locale.ROOT, "| %s | %d | %d/%d/%d | %s%s | %s | %s%s | %.2f | %.1f | %.1f | %.2f |\n",
                    s.matchup(), s.pairs(), s.winsA(), s.drawsA(), s.lossesA(),
                    s.pointsShareA().format(3), s.mirrored() ? "" : s.pointsShareA().excludes(0.5) ? " **≠0.5**" : "",
                    s.goalDiffA().format(3), s.pointsShareBlue().format(3), s.pointsShareBlue().excludes(0.5) ? " **≠0.5**" : "",
                    s.goalsPerGame(), s.shotsPerGame(), 100 * s.passCompletion(), s.offsidesPerGame()));
        }
        if (!usage.isEmpty()) {
            md.append("\n## Strategy distribution (rounds in force, all games)\n\n");
            for (Map.Entry<String, Map<String, Integer>> e : usage.entrySet()) {
                md.append("- **").append(e.getKey()).append("**: ").append(e.getValue()).append('\n');
            }
        }
        md.append(extraMarkdown);
        Files.writeString(dir.resolve("summary.md"), md.toString(), StandardCharsets.UTF_8);
    }
}
