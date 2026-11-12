package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.Bench;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PlayerState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Names are display only, but two managers must be able to tell every player apart, mirror matches included. */
class SquadNamesTest {
    private static MatchState fixture(Archetype blue, Archetype red) {
        return Squads.createFixture(new FixtureOptions(blue, red, FormationId.F_4_3_3, FormationId.F_4_4_2, 42));
    }

    private static List<String> names(MatchState s, boolean ids) {
        List<String> out = new ArrayList<>();
        for (PlayerState p : s.players()) out.add(ids ? p.id() : p.name());
        for (Bench b : List.of(s.benches().blue(), s.benches().red())) {
            for (Bench.Player p : b.players()) out.add(ids ? p.id() : p.name());
        }
        return out;
    }

    private static List<String> surnames(MatchState s) {
        return names(s, false).stream().map(n -> n.substring(n.indexOf(' ') + 1)).toList();
    }

    @Test
    void everyPairingShowsThirtySixDifferentSurnames() {
        for (Archetype blue : Archetype.values()) {
            for (Archetype red : Archetype.values()) {
                List<String> surnames = surnames(fixture(blue, red));
                assertEquals(36, surnames.size());
                assertEquals(36, new HashSet<>(surnames).size(), blue + " v " + red + ": " + surnames);
            }
        }
    }

    @Test
    void aMirrorRenamesOnlyRedAndKeepsEveryId() {
        MatchState mirror = fixture(Archetype.BALANCED, Archetype.BALANCED);
        MatchState other = fixture(Archetype.BALANCED, Archetype.COUNTER);
        assertEquals(names(other, false).subList(0, 11), names(mirror, false).subList(0, 11), "Blue's names do not depend on the opponent");
        MatchState redMirror = fixture(Archetype.COUNTER, Archetype.COUNTER);
        List<String> mirrorIds = names(redMirror, true);
        List<String> plainIds = names(fixture(Archetype.POSSESSION, Archetype.COUNTER), true);
        assertEquals(plainIds.subList(11, 22), mirrorIds.subList(11, 22), "ids, and so lineups and results, are unchanged");
    }
}
