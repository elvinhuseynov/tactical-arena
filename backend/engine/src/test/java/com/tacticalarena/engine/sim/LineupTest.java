package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TeamId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** D-089: a lineup decides who stands in which slot; the slot still decides the position and role played. */
class LineupTest {
    private static MatchState fixture(List<String> blueLineup) {
        return Squads.createFixture(new FixtureOptions(Archetype.BALANCED, Archetype.COUNTER, FormationId.F_4_3_3,
                FormationId.F_4_4_2, 42, blueLineup, null));
    }

    private static List<String> natural() {
        return fixture(null).players().stream().filter(p -> p.teamId() == TeamId.BLUE).map(PlayerState::id).toList();
    }

    private static PlayerState inSlot(MatchState s, int slot) {
        return s.players().stream().filter(p -> p.teamId() == TeamId.BLUE && p.slot() == slot).findFirst().orElseThrow();
    }

    @Test
    void theNaturalLineupChangesNothing() {
        MatchState none = fixture(null);
        MatchState explicit = fixture(natural());
        assertEquals(none, explicit);
        RoundResult a = RoundSimulator.simulateRound(none, Map.of(), Matches.CONFIG);
        RoundResult b = RoundSimulator.simulateRound(explicit, Map.of(), Matches.CONFIG);
        assertEquals(a.events(), b.events());
        assertEquals(a.nextState(), b.nextState());
    }

    @Test
    void aSwapMovesPlayersBetweenSlotsButNotTheirAttributes() {
        List<String> lineup = new ArrayList<>(natural());
        MatchState base = fixture(null);
        int fb = inSlot(base, 1).position() == Position.FB ? 1 : 4;
        int st = base.players().stream().filter(p -> p.teamId() == TeamId.BLUE && p.position() == Position.ST).findFirst().orElseThrow().slot();
        Collections.swap(lineup, fb, st);
        MatchState swapped = fixture(lineup);
        PlayerState striker = base.players().stream().filter(p -> p.id().equals(lineup.get(fb))).findFirst().orElseThrow();
        PlayerState nowFullBack = inSlot(swapped, fb);
        assertEquals(striker.id(), nowFullBack.id());
        assertEquals(Position.FB, nowFullBack.position());
        assertEquals(Position.ST, nowFullBack.naturalPosition());
        assertEquals(striker.attributes(), nowFullBack.attributes());
        assertEquals(inSlot(base, fb).x(), nowFullBack.x());
        assertEquals(inSlot(base, fb).role(), nowFullBack.role());
        PlayerState afterRound = RoundSimulator.simulateRound(swapped, Map.of(), Matches.CONFIG).nextState().players().stream()
                .filter(p -> p.id().equals(striker.id())).findFirst().orElseThrow();
        assertEquals(Position.ST, afterRound.naturalPosition(), "the natural position survives the round");
    }

    @Test
    void invalidLineupsAreRefused() {
        List<String> ids = natural();
        List<String> duplicate = new ArrayList<>(ids);
        duplicate.set(5, ids.get(6));
        List<String> foreign = new ArrayList<>(ids);
        foreign.set(5, "RED-COUNTER-5");
        List<String> keeperOut = new ArrayList<>(ids);
        Collections.swap(keeperOut, 0, 5);
        for (List<String> bad : List.of(ids.subList(0, 10), duplicate, foreign, keeperOut)) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> fixture(bad));
            assertTrue(e.getMessage().startsWith("BLUE lineup"), e.getMessage());
        }
    }
}
