package com.tacticalarena.engine.model;

import java.util.List;

/**
 * Authoritative server state. {@code activeOrders} and {@code rngState} are private and must never reach
 * a client before full time; use {@link com.tacticalarena.engine.validation.PublicProjection}.
 *
 * @param roundIndex          rounds already played, 0..10
 * @param firstHalfKickoff    team that kicked off the first half; the other team kicks off the second
 * @param rngState            unsigned 32-bit Mulberry32 state
 */
public record MatchState(
        String engineVersion,
        String balanceVersion,
        int roundIndex,
        int simulatedSecond,
        PerTeam<Integer> score,
        Ball ball,
        TeamId possessionTeamId,
        List<PlayerState> players,
        PerTeam<ManagerOrders> activeOrders,
        TeamId firstHalfKickoff,
        long rngState,
        PendingRestart pendingRestart) {

    public static final int ROUND_SECONDS = 540;
    public static final int ROUNDS = 10;
    public static final int HALF_TIME_SECONDS = 2700;
    public static final int FULL_TIME_SECONDS = 5400;

    public MatchState {
        players = List.copyOf(players);
    }

    /** A state with no restart carried over from the previous round. */
    public MatchState(String engineVersion, String balanceVersion, int roundIndex, int simulatedSecond,
                      PerTeam<Integer> score, Ball ball, TeamId possessionTeamId, List<PlayerState> players,
                      PerTeam<ManagerOrders> activeOrders, TeamId firstHalfKickoff, long rngState) {
        this(engineVersion, balanceVersion, roundIndex, simulatedSecond, score, ball, possessionTeamId, players,
                activeOrders, firstHalfKickoff, rngState, null);
    }

    public MatchPhase phase() {
        if (simulatedSecond >= FULL_TIME_SECONDS) return MatchPhase.FULL_TIME;
        if (simulatedSecond == HALF_TIME_SECONDS) return MatchPhase.HALF_TIME;
        return simulatedSecond < HALF_TIME_SECONDS ? MatchPhase.FIRST_HALF : MatchPhase.SECOND_HALF;
    }
}
