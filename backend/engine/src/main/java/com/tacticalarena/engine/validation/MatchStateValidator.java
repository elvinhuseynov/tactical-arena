package com.tacticalarena.engine.validation;

import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.pitch.Pitch;
import com.tacticalarena.engine.tactics.OrderValidator;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class MatchStateValidator {
    private MatchStateValidator() {
    }

    private static boolean inRange(double v, double min, double max) {
        return Double.isFinite(v) && v >= min && v <= max;
    }

    private static void fail(String message) {
        throw new IllegalStateException(message);
    }

    public static void validate(MatchState s) {
        if (s.players().size() != 22) fail("Fixture must contain exactly 22 players");
        Set<String> ids = new HashSet<>();
        for (PlayerState p : s.players()) {
            if (!ids.add(p.id())) fail("Duplicate player id: " + p.id());
            if (p.teamId() == null || p.zone() == null || p.zone().lane() == null || p.zone().band() == null) {
                fail("Invalid zone " + p.id());
            }
            if (!inRange(p.x(), 0, Pitch.SIZE) || !inRange(p.y(), 0, Pitch.SIZE)) fail("Invalid coords " + p.id());
            if (!Pitch.zoneOf(p.teamId(), p.x(), p.y()).equals(p.zone())) fail("Zone/coordinate mismatch " + p.id());
            if (!inRange(p.energy(), 0, 10000)) fail("Invalid energy " + p.id());
            if (p.isGoalkeeper() != (p.position() == com.tacticalarena.engine.model.Position.GK)) {
                fail("Keeper flag mismatch " + p.id());
            }
            for (int v : p.attributes().values()) {
                if (!inRange(v, 1, 100)) fail("Invalid attribute for player " + p.id());
            }
        }
        for (TeamId team : TeamId.values()) {
            List<PlayerState> side = s.players().stream().filter(p -> p.teamId() == team).toList();
            if (side.size() != 11) fail("Expected 11 players on " + team);
            if (side.stream().filter(PlayerState::isGoalkeeper).count() != 1) fail("Expected one keeper on " + team);
            Set<Integer> slots = new HashSet<>();
            for (PlayerState p : side) {
                if (p.slot() < 0 || p.slot() > 10 || !slots.add(p.slot())) fail("Invalid formation slot " + p.id());
                if ((p.slot() == 0) != p.isGoalkeeper()) fail("Formation slot 0 must be the goalkeeper on " + team);
            }
            OrderValidator.validate(s.activeOrders().get(team), team, s);
            Integer score = s.score().get(team);
            if (score == null || score < 0) fail("Invalid score for " + team);
        }
        if (!inRange(s.roundIndex(), 0, MatchState.ROUNDS)) fail("Invalid round index");
        if (s.simulatedSecond() != s.roundIndex() * MatchState.ROUND_SECONDS) fail("Simulated second must match round index");
        if (!inRange(s.ball().x(), 0, Pitch.SIZE) || !inRange(s.ball().y(), 0, Pitch.SIZE)) fail("Invalid ball");
        if (s.ball().holderId() != null && !ids.contains(s.ball().holderId())) fail("Unknown ball carrier");
        if (s.ball().holderId() != null) {
            TeamId holderTeam = s.players().stream().filter(p -> p.id().equals(s.ball().holderId()))
                    .findFirst().orElseThrow().teamId();
            if (holderTeam != s.possessionTeamId()) fail("Possession team does not match ball carrier");
        }
        if (s.firstHalfKickoff() == null) fail("Missing kickoff team");
        if (!inRange(s.rngState(), 0, 0xFFFFFFFFL)) fail("Invalid PRNG state");
    }
}
