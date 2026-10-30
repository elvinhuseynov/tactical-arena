package com.tacticalarena.api.rooms;

import com.tacticalarena.engine.model.TeamId;

/** A manager's place in a room. The token is his secret: every later request must carry it (header X-Seat-Token). */
public record Seat(String code, TeamId team, String token) {
}
