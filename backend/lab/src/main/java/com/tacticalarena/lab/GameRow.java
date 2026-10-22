package com.tacticalarena.lab;

import com.tacticalarena.engine.model.TeamId;

/**
 * One played game, enough to reproduce it exactly: {@code fixtureSeed}, policy seeds, sides, squads,
 * formations and the config hash. Team-indexed arrays are [BLUE, RED].
 */
public record GameRow(
        String suite,
        String matchup,
        int pair,
        long fixtureSeed,
        TeamId sideOfA,
        String policyBlue,
        String policyRed,
        long policySeedBlue,
        long policySeedRed,
        String squadBlue,
        String squadRed,
        String formationBlue,
        String formationRed,
        int[] goals,
        int[] shots,
        double[] chanceQuality,
        int[] possessionSeconds,
        int[] passesAttempted,
        int[] passesCompleted,
        int[] turnoversLost,
        int[] dangerousTurnovers,
        int[] offsides,
        String engineVersion,
        String configHash) {

    public int i(TeamId team) {
        return team.ordinal();
    }

    /** Points for side A: 1 win, 0.5 draw, 0 loss. */
    public double pointsA() {
        int a = goals[sideOfA.ordinal()];
        int b = goals[sideOfA.opponent().ordinal()];
        return a > b ? 1 : a == b ? 0.5 : 0;
    }

    public int goalDiffA() {
        return goals[sideOfA.ordinal()] - goals[sideOfA.opponent().ordinal()];
    }

    public static final String CSV_HEADER = "suite,matchup,pair,fixtureSeed,sideOfA,policyBlue,policyRed,policySeedBlue,"
            + "policySeedRed,squadBlue,squadRed,formationBlue,formationRed,goalsBlue,goalsRed,shotsBlue,shotsRed,"
            + "cqBlue,cqRed,possBlue,possRed,passAttBlue,passAttRed,passCompBlue,passCompRed,lostBlue,lostRed,"
            + "dangerLostBlue,dangerLostRed,offsidesBlue,offsidesRed,engineVersion,configHash";

    public String csv() {
        return String.join(",", suite, '"' + matchup + '"', String.valueOf(pair), String.valueOf(fixtureSeed),
                sideOfA.name(), policyBlue, policyRed, String.valueOf(policySeedBlue), String.valueOf(policySeedRed),
                squadBlue, squadRed, formationBlue, formationRed, pairCsv(goals), pairCsv(shots),
                String.format(java.util.Locale.ROOT, "%.3f,%.3f", chanceQuality[0], chanceQuality[1]),
                pairCsv(possessionSeconds), pairCsv(passesAttempted), pairCsv(passesCompleted), pairCsv(turnoversLost),
                pairCsv(dangerousTurnovers), pairCsv(offsides), engineVersion, configHash);
    }

    private static String pairCsv(int[] v) {
        return v[0] + "," + v[1];
    }
}
