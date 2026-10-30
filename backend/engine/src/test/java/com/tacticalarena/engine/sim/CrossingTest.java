package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.RoundResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** D-082: open-play crosses are an aerial duel in the box, and a won duel is a header by the man who won it. */
class CrossingTest {
    @Test
    void aWonCrossIsAHeaderByItsTargetAndEveryCrossShowsItsDuel() {
        int crosses = 0;
        int won = 0;
        List<RoundResult> rounds = LongStream.rangeClosed(1, 16).boxed().flatMap(seed -> Matches.fullMatch(seed).stream()).toList();
        for (RoundResult r : rounds) {
            List<MatchEvent> events = r.events();
            for (int i = 0; i < events.size(); i++) {
                MatchEvent e = events.get(i);
                if (e.type() != EventType.PASS || !"CROSS".equals(e.evidence().get("passType")) || e.evidence().get("setPiece") != null) continue;
                crosses++;
                assertNotNull(e.evidence().get("accuracy"), e.id());
                assertNotNull(e.evidence().get("headerWinProbability"), e.id());
                if (!Boolean.TRUE.equals(e.evidence().get("completed"))) continue;
                won++;
                MatchEvent next = events.get(i + 1);
                assertEquals(EventType.SHOT, next.type(), "a won cross " + e.id() + " is followed by " + next.type());
                assertEquals(e.targetId(), next.actorId(), e.id());
                assertEquals(Boolean.TRUE, next.evidence().get("header"), e.id());
            }
        }
        assertTrue(crosses > 40, "too few open-play crosses: " + crosses);
        assertTrue(won > 5 && won < crosses / 2, won + " of " + crosses + " crosses won in the air");
    }
}
