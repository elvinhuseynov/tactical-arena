package com.tacticalarena.engine.model;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Viewer-only staging of one round (D-076). The simulation resolves an action instantly and then moves everyone for
 * the action's duration; this track lays the same outcome out in time so it can be watched: the ball flies at a
 * ball's speed, dead balls go out and are placed, set pieces have their own phase. It is recorded from the engine's
 * own movement model and never feeds back into the simulation, policies or the lab ({@link ReplayFrame} stays the
 * authoritative per-action keyframe list). Only observable information: positions, ball, holder and phase.
 *
 * @param playerIds order of the {@code xy} pairs in every frame
 * @param frames    sorted by {@code ds}; consecutive frames are linearly interpolated, equal {@code ds} is a cut
 * @param flights   every ball movement between players or out of play, for drawing pass/shot/carry lines
 * @param cues      when each event of the round becomes visible on the track
 */
public record Broadcast(List<String> playerIds, List<Frame> frames, List<Flight> flights, List<Cue> cues) {

    public enum BallState { HELD, IN_FLIGHT, OUT_OF_PLAY, PLACED }

    /** What the match is doing; anything but {@code PLAY} is a stoppage or a set piece being prepared. */
    public enum Phase { PLAY, BALL_OUT, GOAL, FOUL, OFFSIDE, KICKOFF, CORNER, THROW_IN, GOAL_KICK, FREE_KICK, PENALTY, KEEPER_BALL }

    public enum FlightKind { PASS, LONG_BALL, THROUGH_BALL, CROSS, CLEARANCE, SHOT, CARRY, LOOSE }

    /**
     * @param ds         match time in tenths of a second
     * @param holderId   player with the ball at his feet, or null while it travels, is out or waits at a spot
     * @param phaseTeam  team the stoppage or set piece belongs to (the side taking it, or the scorer); else null
     * @param xy         x, y of each player in {@code playerIds} order, same units as {@link PublicMatchView}
     */
    public record Frame(int ds, Point ball, BallState ballState, String holderId, Phase phase, TeamId phaseTeam, int[] xy) {
        /** Value equality including the coordinates (records compare arrays by reference). */
        @Override
        public boolean equals(Object o) {
            return o instanceof Frame f && ds == f.ds && ball.equals(f.ball) && ballState == f.ballState
                    && Objects.equals(holderId, f.holderId) && phase == f.phase && phaseTeam == f.phaseTeam
                    && Arrays.equals(xy, f.xy);
        }

        @Override
        public int hashCode() {
            return Objects.hash(ds, ball, ballState, holderId, phase, phaseTeam) * 31 + Arrays.hashCode(xy);
        }

        @Override
        public String toString() {
            return "Frame[ds=" + ds + ", ball=" + ball + ", " + ballState + ", holder=" + holderId + ", " + phase + "]";
        }
    }

    /** @param eventId the event this ball movement belongs to, or null for a loose ball between events */
    public record Flight(String eventId, FlightKind kind, int fromDs, int toDs, Point from, Point to, boolean completed) {
    }

    public record Cue(int ds, String eventId) {
    }
}
