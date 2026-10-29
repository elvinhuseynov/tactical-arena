package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.PrivateAudit;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TeamId;
import org.junit.jupiter.api.Test;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TA-014/015: bots get exactly a human manager's information and permissions, and play deterministically. */
class PolicyTest {
    private static final EngineBalanceConfig CONFIG = EngineBalanceConfig.defaults();

    private static MatchState fixture(long seed) {
        return Squads.createFixture(new FixtureOptions(Archetype.BALANCED, Archetype.COUNTER,
                FormationId.F_4_3_3, FormationId.F_4_4_2, seed));
    }

    private static void reachable(Type type, Set<Class<?>> seen) {
        if (type instanceof ParameterizedType p) {
            reachable(p.getRawType(), seen);
            for (Type arg : p.getActualTypeArguments()) reachable(arg, seen);
        } else if (type instanceof WildcardType w) {
            for (Type b : w.getUpperBounds()) reachable(b, seen);
        } else if (type instanceof Class<?> c && seen.add(c)) {
            if (c.isRecord()) for (RecordComponent rc : c.getRecordComponents()) reachable(rc.getGenericType(), seen);
            for (Class<?> permitted : c.isSealed() ? c.getPermittedSubclasses() : new Class<?>[0]) reachable(permitted, seen);
        }
    }

    @Test
    void policyContextCannotReachPrivateState() {
        Set<Class<?>> types = new HashSet<>();
        reachable(PolicyContext.class, types);
        assertFalse(types.contains(MatchState.class), "MatchState (hidden orders, RNG) reachable from PolicyContext");
        assertFalse(types.contains(PrivateAudit.class), "PrivateAudit reachable from PolicyContext");
        assertFalse(types.contains(RoundResult.class), "RoundResult (carries private audit) reachable from PolicyContext");
        for (Class<?> c : types) {
            if (!c.isRecord()) continue;
            for (RecordComponent rc : c.getRecordComponents()) {
                assertFalse(Set.of("rngState", "activeOrders", "ordersUsed").contains(rc.getName()), c + "." + rc.getName());
            }
        }
    }

    /** Records every context it is given, and otherwise behaves like another policy. */
    private static final class Spy implements Policy {
        final Policy inner;
        final List<PolicyContext> seen = new ArrayList<>();

        Spy(Policy inner) {
            this.inner = inner;
        }

        @Override
        public String name() {
            return "SPY";
        }

        @Override
        public ManagerOrders decide(PolicyContext context) {
            seen.add(context);
            return inner.decide(context);
        }
    }

    @Test
    void runnerShowsEachSideOnlyItsOwnPlanAndThePublicRecord() {
        Spy blue = new Spy(new ObservationalCounterPolicy());
        MatchRunner.PlayedMatch match = MatchRunner.play(fixture(3), PerTeam.of(blue, new RandomPolicy(99)), CONFIG);
        assertEquals(MatchState.ROUNDS, blue.seen.size());
        for (int r = 0; r < blue.seen.size(); r++) {
            PolicyContext c = blue.seen.get(r);
            assertEquals(TeamId.BLUE, c.team());
            assertEquals(r, c.history().size());
            ManagerOrders expectedOwn = r == 0 ? fixture(3).activeOrders().blue() : match.ordersByRound().blue().get(r - 1);
            assertEquals(expectedOwn, c.ownOrders());
            String everythingSeen = c.view().toString() + c.history();
            for (ManagerOrders redPlan : match.ordersByRound().red()) {
                assertFalse(everythingSeen.contains(redPlan.tactics().toString()), "RED's plan leaked to BLUE");
            }
        }
    }

    @Test
    void policyMatchesAreReproducibleAndUseLegalOrders() {
        for (String a : Policies.NAMES) {
            for (String b : Policies.NAMES) {
                MatchRunner.PlayedMatch first = MatchRunner.play(fixture(11),
                        PerTeam.of(Policies.create(a, 5), Policies.create(b, 6)), CONFIG);
                MatchRunner.PlayedMatch second = MatchRunner.play(fixture(11),
                        PerTeam.of(Policies.create(a, 5), Policies.create(b, 6)), CONFIG);
                assertEquals(first.finalState(), second.finalState(), a + " vs " + b);
                assertEquals(first.ordersByRound(), second.ordersByRound(), a + " vs " + b);
                assertTrue(first.finalState().simulatedSecond() == MatchState.FULL_TIME_SECONDS);
            }
        }
    }

    @Test
    void adaptivePoliciesActuallyAdapt() {
        MatchRunner.PlayedMatch match = MatchRunner.play(fixture(21),
                PerTeam.of(new ObservationalCounterPolicy(), new ReactivePolicy()), CONFIG);
        assertTrue(new HashSet<>(match.ordersByRound().blue()).size() > 1, "COUNTER never changed its plan");
        assertTrue(new HashSet<>(match.ordersByRound().red()).size() > 1, "REACTIVE never changed its plan");
    }

    @Test
    void roundByRoundPlayReplaysEarlierRoundsExactlyWhenOrdersAreAdded() {
        MatchState start = fixture(31);
        ManagerOrders first = start.activeOrders().blue();
        ManagerOrders second = first.withTactics(new com.tacticalarena.engine.model.TeamTactics(
                com.tacticalarena.engine.model.TeamTactics.BuildUp.DIRECT, com.tacticalarena.engine.model.TeamTactics.DefensivePosture.HIGH,
                com.tacticalarena.engine.model.TeamTactics.AttackFocus.LEFT, com.tacticalarena.engine.model.TeamTactics.DefensiveWidth.NARROW,
                com.tacticalarena.engine.model.TeamTactics.AfterRegain.COUNTER));
        MatchRunner.PlayedMatch one = MatchRunner.play(start,
                PerTeam.of(new ScriptedPolicy(List.of(first)), Policies.create("COUNTER", 0)), CONFIG, 1);
        MatchRunner.PlayedMatch two = MatchRunner.play(start,
                PerTeam.of(new ScriptedPolicy(List.of(first, second)), Policies.create("COUNTER", 0)), CONFIG, 2);
        assertEquals(1, one.rounds().size());
        assertEquals(2, two.rounds().size());
        assertEquals(one.rounds().get(0), two.rounds().get(0), "adding round 2's orders must not change round 1");
        assertEquals(second, two.ordersByRound().blue().get(1));
    }
}
