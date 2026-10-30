package com.tacticalarena.engine.model;

import java.util.List;

/** The only match-state shape a client may receive. It structurally cannot carry orders or RNG state. */
public record PublicMatchView(
        String engineVersion,
        String balanceVersion,
        int roundIndex,
        int simulatedSecond,
        MatchPhase phase,
        PerTeam<Integer> score,
        Ball ball,
        TeamId possessionTeamId,
        List<PublicPlayer> players) {

    /** {@code role} is public only while roles are fixed defaults; hide it once roles become an order. */
    /** @param naturalPosition the position he was picked for; differs from {@code position} when a lineup moved him (D-089) */
    public record PublicPlayer(String id, String name, TeamId teamId, Position position, String role, Zone zone,
                               int x, int y, int energy, boolean goalkeeper, Attributes attributes, Position naturalPosition) {
    }
}
