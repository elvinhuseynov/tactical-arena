package com.tacticalarena.engine.model;

/**
 * A restart whose set-up was still under way when a round ended (D-084). The next round resumes it at the same spot
 * with the same taker instead of taking it wherever the taker happened to stand. It is visible on the pitch (the
 * ball is out of play), so it is not secret. A half-time or full-time whistle drops it.
 *
 * @param restart throw-in, corner, free kick or penalty
 * @param takerId the player taking it; his team takes the restart
 * @param spotX   where the ball is placed, absolute
 * @param spotY   where the ball is placed, absolute
 */
public record PendingRestart(String restart, String takerId, int spotX, int spotY) {
}
