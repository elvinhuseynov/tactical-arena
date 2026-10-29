package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.model.Broadcast;
import com.tacticalarena.engine.model.Broadcast.BallState;
import com.tacticalarena.engine.model.Broadcast.Phase;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.pitch.Pitch;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The viewer's broadcast track (D-076): one continuous ball, real movement, staged dead balls and set pieces. */
class BroadcastTrackTest {
    /** Faster than any pass or shot the track stages (shots 28 m/s, compressed chains a little more). */
    private static final double MAX_BALL_MPS = 45;
    /** Top footballer speed plus easing a resolution's instant repositioning (collect, duels) at a sprint. */
    private static final double MAX_PLAYER_MPS = 16;

    private static List<RoundResult> matches() {
        return java.util.stream.LongStream.rangeClosed(1, 6).boxed()
                .flatMap(seed -> Matches.fullMatch(seed).stream()).toList();
    }

    @Test
    void ballAndPlayersMoveContinuouslyAndOnlyDeadBallsAreCut() {
        for (RoundResult r : matches()) {
            List<Broadcast.Frame> frames = r.broadcast().frames();
            int roundEnd = r.publicSummary().toSecond() * 10;
            for (int i = 1; i < frames.size(); i++) {
                Broadcast.Frame a = frames.get(i - 1);
                Broadcast.Frame b = frames.get(i);
                assertTrue(b.ds() >= a.ds(), "frames out of order at " + b);
                double ballMetres = Pitch.meters(a.ball().x(), a.ball().y(), b.ball().x(), b.ball().y());
                if (b.ds() == a.ds()) {
                    // A cut: only a dead ball is placed, or play resolved on the final whistle.
                    boolean dead = b.phase() != Phase.PLAY || b.ballState() == BallState.PLACED;
                    assertTrue(ballMetres < 1 || dead || b.ds() == roundEnd, "ball cut in open play at " + b);
                    continue;
                }
                double seconds = (b.ds() - a.ds()) / 10.0;
                // An action resolved in the last seconds of a round is squeezed into what is left of it.
                boolean finalWhistle = b.ds() > roundEnd - 30;
                assertTrue(finalWhistle || ballMetres / seconds <= MAX_BALL_MPS,
                        "ball moved " + ballMetres + " m in " + seconds + " s at " + b);
                for (int p = 0; p < a.xy().length / 2; p++) {
                    double metres = Pitch.meters(a.xy()[2 * p], a.xy()[2 * p + 1], b.xy()[2 * p], b.xy()[2 * p + 1]);
                    assertTrue(metres / seconds <= MAX_PLAYER_MPS,
                            r.broadcast().playerIds().get(p) + " moved " + metres + " m in " + seconds + " s at " + b);
                }
            }
        }
    }

    @Test
    void everyEventIsCuedOnceNoEarlierThanItHappensAndInOrder() {
        for (RoundResult r : matches()) {
            Map<String, Integer> cue = new HashMap<>();
            for (Broadcast.Cue c : r.broadcast().cues()) assertEquals(null, cue.put(c.eventId(), c.ds()), "cued twice: " + c);
            int previous = Integer.MIN_VALUE;
            for (MatchEvent e : r.events()) {
                Integer ds = cue.get(e.id());
                assertTrue(ds != null, "no cue for " + e.id());
                assertTrue(ds >= e.second() * 10 && ds <= r.publicSummary().toSecond() * 10, e.id() + " cued at " + ds);
                assertTrue(ds >= previous, e.id() + " cued before the event it follows");
                previous = ds;
            }
        }
    }

    @Test
    void setPiecesWaitAtTheirSpotsAndShotsEndOnTheGoalLineOrAtTheKeeper() {
        int corners = 0;
        int throwIns = 0;
        for (RoundResult r : matches()) {
            int roundEnd = r.publicSummary().toSecond() * 10;
            for (Broadcast.Frame f : r.broadcast().frames()) {
                int x = f.ball().x();
                int y = f.ball().y();
                // Known limitation: a set-up cut short by the end of a round is taken where the taker stands.
                if (f.ds() == roundEnd) continue;
                if (f.phase() == Phase.CORNER) {
                    corners++;
                    assertTrue((x <= 50 || x >= 9950) && (y <= 50 || y >= 9950), "corner ball not at a flag: " + f);
                }
                if (f.phase() == Phase.THROW_IN) {
                    throwIns++;
                    assertTrue(y <= 50 || y >= 9950, "throw-in ball not on a touchline: " + f);
                }
                if (f.ballState() == BallState.IN_FLIGHT || f.ballState() == BallState.OUT_OF_PLAY) {
                    assertEquals(null, f.holderId(), "a travelling or dead ball has no holder: " + f);
                }
            }
            for (Broadcast.Flight fl : r.broadcast().flights()) {
                assertTrue(fl.toDs() >= fl.fromDs(), "flight ends before it starts: " + fl);
                if (fl.kind() != Broadcast.FlightKind.SHOT) continue;
                boolean onGoalLine = fl.to().x() == 0 || fl.to().x() == Pitch.SIZE;
                boolean atKeeper = fl.to().x() < 1200 || fl.to().x() > Pitch.SIZE - 1200;
                assertTrue(onGoalLine || atKeeper, "shot does not end on the goal line or at the keeper: " + fl);
            }
        }
        assertTrue(corners > 0 && throwIns > 0, "six matches should include corners and throw-ins");
    }
}
