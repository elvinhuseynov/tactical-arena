package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.ReplayFrame;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.pitch.Pitch;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * D-080: pressers take different roles instead of one spot, teammates keep their distance, and a forward waits on
 * a defender's shoulder rather than on top of him. Read from the keyframe after each completed open-play pass or
 * carry; 0.6.1 had two teammates within 1.5 m in 50% of these frames and three defenders on the ball in 21%.
 */
class PressingShapeTest {
    private record Shape(int frames, int clumped, int piled, int overlapped) {
    }

    private static Shape measure() {
        int frames = 0;
        int clumped = 0;
        int piled = 0;
        int overlapped = 0;
        List<RoundResult> rounds = LongStream.rangeClosed(1, 8).boxed().flatMap(seed -> Matches.fullMatch(seed).stream()).toList();
        for (RoundResult r : rounds) {
            Map<String, MatchEvent> byId = new HashMap<>();
            for (MatchEvent e : r.events()) byId.put(e.id(), e);
            for (ReplayFrame f : r.replay()) {
                MatchEvent e = byId.get(f.eventId());
                if (e == null || f.possessionTeamId() == null || !Boolean.TRUE.equals(e.evidence().get("completed"))) continue;
                if (e.type() != EventType.PASS && e.type() != EventType.DRIBBLE) continue;
                frames++;
                List<ReplayFrame.PlayerPosition> outfield = f.players().stream().filter(p -> !p.id().endsWith("-1")).toList();
                boolean clump = false;
                boolean overlap = false;
                int nearBall = 0;
                for (int i = 0; i < outfield.size(); i++) {
                    ReplayFrame.PlayerPosition a = outfield.get(i);
                    boolean aAttacks = a.id().startsWith(f.possessionTeamId().name());
                    double fromBall = Pitch.meters(a.x(), a.y(), f.ball().x(), f.ball().y());
                    if (!aAttacks && fromBall < 4) nearBall++;
                    for (int j = i + 1; j < outfield.size(); j++) {
                        ReplayFrame.PlayerPosition b = outfield.get(j);
                        double d = Pitch.meters(a.x(), a.y(), b.x(), b.y());
                        boolean same = aAttacks == b.id().startsWith(f.possessionTeamId().name());
                        if (same && d < 1.5) clump = true;
                        if (!same && d < 1.0 && fromBall > 5) overlap = true;
                    }
                }
                if (clump) clumped++;
                if (nearBall >= 3) piled++;
                if (overlap) overlapped++;
            }
        }
        return new Shape(frames, clumped, piled, overlapped);
    }

    @Test
    void pressersSpreadOutAndPlayersKeepTheirDistance() {
        Shape s = measure();
        assertTrue(s.frames() > 1000, "too few frames: " + s.frames());
        assertTrue(s.piled() < 0.03 * s.frames(), s.piled() + " of " + s.frames() + " frames had 3+ defenders on the ball");
        assertTrue(s.clumped() < 0.05 * s.frames(), s.clumped() + " of " + s.frames() + " frames had teammates within 1.5 m");
        assertTrue(s.overlapped() < 0.03 * s.frames(), s.overlapped() + " of " + s.frames()
                + " frames had a defender on top of an attacker away from the ball");
    }
}
