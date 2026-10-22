package com.tacticalarena.engine.model;

import java.util.List;

/** Sanitized public summary built from recorded events only; contains no orders. */
public record RoundSummary(
        int roundIndex,
        int fromSecond,
        int toSecond,
        PerTeam<Integer> goals,
        PerTeam<Integer> shots,
        PerTeam<Integer> shotsOnTarget,
        PerTeam<Double> chanceQuality,
        PerTeam<Integer> possessionSeconds,
        PerTeam<Integer> secondsInOpponentHalf,
        PerTeam<Integer> passesAttempted,
        PerTeam<Integer> passesCompleted,
        PerTeam<BandCounts> turnoversLostByBand,
        PerTeam<Integer> corners,
        PerTeam<Integer> foulsCommitted,
        List<KeyEvent> keyEvents) {

    /** Counts by band in the losing team's own perspective; DEFENSIVE losses are the dangerous ones. */
    public record BandCounts(int defensive, int buildup, int attacking, int finalThird) {
        public static final BandCounts ZERO = new BandCounts(0, 0, 0, 0);

        public BandCounts plus(Band band) {
            return switch (band) {
                case DEFENSIVE -> new BandCounts(defensive + 1, buildup, attacking, finalThird);
                case BUILDUP -> new BandCounts(defensive, buildup + 1, attacking, finalThird);
                case ATTACKING -> new BandCounts(defensive, buildup, attacking + 1, finalThird);
                case FINAL_THIRD -> new BandCounts(defensive, buildup, attacking, finalThird + 1);
            };
        }
    }

    public record KeyEvent(String eventId, int second, EventType type, TeamId teamId, String actorId,
                           List<String> reasonCodes, List<String> explanations) {
    }
}
