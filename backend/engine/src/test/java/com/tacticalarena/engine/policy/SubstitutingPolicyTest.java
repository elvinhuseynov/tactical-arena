package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.Substitution;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.policy.MatchRunner.PlayedMatch;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** D-095: a bot substitutes its most tired players, within the rules, from what any manager can see. */
class SubstitutingPolicyTest {
    private static final EngineBalanceConfig CONFIG = EngineBalanceConfig.defaults();

    private static PlayedMatch play(long seed) {
        MatchState start = Squads.createFixture(new FixtureOptions(Archetype.BALANCED, Archetype.COUNTER, FormationId.F_4_3_3,
                FormationId.F_4_4_2, seed));
        return MatchRunner.play(start, PerTeam.of(new PassivePolicy(), new SubstitutingPolicy(new ObservationalCounterPolicy())), CONFIG);
    }

    @Test
    void replacesTiredPlayersLikeForLikeWithinTheLimits() {
        PlayedMatch match = play(11);
        List<List<Substitution>> byRound = match.ordersByRound().red().stream().map(o -> o.substitutions()).toList();
        assertTrue(byRound.get(0).isEmpty(), "never before kick-off");
        int total = byRound.stream().mapToInt(List::size).sum();
        long windows = java.util.stream.IntStream.range(0, byRound.size())
                .filter(r -> r != 5 && !byRound.get(r).isEmpty()).count();
        assertTrue(total > 0, "a full match tires someone enough");
        assertTrue(total <= CONFIG.substitutions().max());
        assertTrue(windows <= CONFIG.substitutions().windows());
        assertTrue(byRound.stream().allMatch(s -> s.size() <= SubstitutingPolicy.Rules.DEFAULT.perWindow()));
        // Each player taken off was tired at the end of the round before; the substitute plays his unit.
        for (int r = 1; r < byRound.size(); r++) {
            MatchState before = match.rounds().get(r - 1).nextState();
            double threshold = 10000 * (r >= 5 ? SubstitutingPolicy.Rules.DEFAULT.tiredEnergy() : SubstitutingPolicy.Rules.DEFAULT.tiredEarly());
            for (Substitution s : byRound.get(r)) {
                PlayerState off = before.players().stream().filter(p -> p.id().equals(s.outId())).findFirst().orElseThrow();
                assertTrue(off.energy() < threshold, off.id() + " was tired");
                assertEquals(off.isGoalkeeper(), before.benches().red().players().stream()
                        .filter(b -> b.id().equals(s.inId())).findFirst().orElseThrow().isGoalkeeper());
            }
        }
        List<MatchEvent> announced = match.rounds().stream().flatMap((RoundResult r) -> r.events().stream())
                .filter(e -> e.type() == EventType.SUBSTITUTION).toList();
        assertEquals(total, announced.size());
        assertTrue(announced.stream().allMatch(e -> e.teamId() == TeamId.RED));
    }

    @Test
    void isDeterministicAndLeavesThePlanAlone() {
        PlayedMatch a = play(5);
        PlayedMatch b = play(5);
        assertEquals(a.finalState(), b.finalState());
        MatchState start = Squads.createFixture(new FixtureOptions(Archetype.BALANCED, Archetype.COUNTER, FormationId.F_4_3_3,
                FormationId.F_4_4_2, 5));
        PlayedMatch plain = MatchRunner.play(start, PerTeam.of(new PassivePolicy(), new ObservationalCounterPolicy()), CONFIG);
        for (int r = 0; r < 10; r++) {
            assertEquals(plain.ordersByRound().red().get(0).formation(), a.ordersByRound().red().get(r).formation());
        }
        assertFalse(a.ordersByRound().blue().stream().anyMatch(o -> !o.substitutions().isEmpty()), "PASSIVE never substitutes");
    }
}
