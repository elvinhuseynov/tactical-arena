package com.tacticalarena.engine.model;

import java.util.List;

/** Authoritative positions after an event resolves. The client interpolates these; it never invents movement. */
/** @param possessionTeamId who has the ball after the event: visible on the pitch, therefore public */
public record ReplayFrame(String eventId, int second, Point ball, TeamId possessionTeamId, List<PlayerPosition> players) {
    public record PlayerPosition(String id, int x, int y) {
    }
}
