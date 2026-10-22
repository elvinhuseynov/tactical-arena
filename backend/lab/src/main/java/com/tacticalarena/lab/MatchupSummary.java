package com.tacticalarena.lab;

import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleFunction;

/**
 * Aggregates for one matchup. Every interval uses the PAIR as its independent unit (two side-swapped games
 * on one seed), never the individual game.
 */
public record MatchupSummary(
        String matchup,
        boolean mirrored,
        int pairs,
        int winsA,
        int drawsA,
        int lossesA,
        Estimate pointsShareA,
        Estimate goalDiffA,
        Estimate pointsShareBlue,
        Estimate shotsForA,
        Estimate shotsAgainstA,
        Estimate chanceQualityForA,
        Estimate chanceQualityAgainstA,
        double goalsPerGame,
        double shotsPerGame,
        double passCompletion,
        double turnoversPerGame,
        double offsidesPerGame) {

    public static MatchupSummary of(Matchup m, List<GameRow> games) {
        int pairs = games.size() / 2;
        int w = 0;
        int d = 0;
        int l = 0;
        double goals = 0;
        double shots = 0;
        double passA = 0;
        double passC = 0;
        double lost = 0;
        double offs = 0;
        for (GameRow g : games) {
            double p = g.pointsA();
            if (p == 1) w++;
            else if (p == 0.5) d++;
            else l++;
            goals += g.goals()[0] + g.goals()[1];
            shots += g.shots()[0] + g.shots()[1];
            passA += g.passesAttempted()[0] + g.passesAttempted()[1];
            passC += g.passesCompleted()[0] + g.passesCompleted()[1];
            lost += g.turnoversLost()[0] + g.turnoversLost()[1];
            offs += g.offsides()[0] + g.offsides()[1];
        }
        int n = games.size();
        return new MatchupSummary(m.id(), m.mirrored(), pairs, w, d, l,
                perPair(games, GameRow::pointsA), perPair(games, GameRow::goalDiffA),
                perPair(games, g -> g.goals()[0] > g.goals()[1] ? 1 : g.goals()[0] == g.goals()[1] ? 0.5 : 0),
                perPair(games, g -> g.shots()[g.sideOfA().ordinal()]),
                perPair(games, g -> g.shots()[g.sideOfA().opponent().ordinal()]),
                perPair(games, g -> g.chanceQuality()[g.sideOfA().ordinal()]),
                perPair(games, g -> g.chanceQuality()[g.sideOfA().opponent().ordinal()]),
                goals / n, shots / n, passC / passA, lost / n, offs / n);
    }

    /** Games arrive as [pair0 A-blue, pair0 A-red, pair1 ...]; average each pair into one unit. */
    static Estimate perPair(List<GameRow> games, ToDoubleFunction<GameRow> metric) {
        double[] units = new double[games.size() / 2];
        for (int i = 0; i < units.length; i++) {
            units[i] = (metric.applyAsDouble(games.get(2 * i)) + metric.applyAsDouble(games.get(2 * i + 1))) / 2;
        }
        return Estimate.of(units);
    }

    public String json() {
        return String.format(Locale.ROOT, """
                    {"matchup": "%s", "mirrored": %b, "pairs": %d, "winsA": %d, "drawsA": %d, "lossesA": %d,
                     "pointsShareA": %s, "goalDiffA": %s, "pointsShareBlue": %s,
                     "shotsForA": %s, "shotsAgainstA": %s, "chanceQualityForA": %s, "chanceQualityAgainstA": %s,
                     "goalsPerGame": %.4f, "shotsPerGame": %.4f, "passCompletion": %.4f, "turnoversPerGame": %.3f, "offsidesPerGame": %.4f}""",
                matchup, mirrored, pairs, winsA, drawsA, lossesA, pointsShareA.json(), goalDiffA.json(),
                pointsShareBlue.json(), shotsForA.json(), shotsAgainstA.json(), chanceQualityForA.json(),
                chanceQualityAgainstA.json(), goalsPerGame, shotsPerGame, passCompletion, turnoversPerGame, offsidesPerGame);
    }
}
