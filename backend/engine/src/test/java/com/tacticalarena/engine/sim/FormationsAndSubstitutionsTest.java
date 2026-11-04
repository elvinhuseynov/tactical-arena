package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.Bench;
import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.Substitution;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.pitch.Pitch;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** D-092 formations and wing-backs, D-093 position follows slot, D-094 substitutions. */
class FormationsAndSubstitutionsTest {
    private static MatchState fixture(FormationId blue, FormationId red) {
        return Squads.createFixture(new FixtureOptions(Archetype.BALANCED, Archetype.COUNTER, blue, red, 42));
    }

    private static List<PlayerState> side(MatchState s, TeamId team) {
        return s.players().stream().filter(p -> p.teamId() == team).toList();
    }

    private static PlayerState inSlot(MatchState s, TeamId team, int slot) {
        return side(s, team).stream().filter(p -> p.slot() == slot).findFirst().orElseThrow();
    }

    private static ManagerOrders orders(MatchState s, TeamId team, List<Substitution> subs, List<String> lineup) {
        ManagerOrders o = s.activeOrders().get(team);
        return new ManagerOrders(o.formation(), o.tactics(), o.targetedOrder(), subs, lineup);
    }

    private static MatchState play(MatchState s, int rounds) {
        for (int i = 0; i < rounds; i++) s = RoundSimulator.simulateRound(s, Map.of(), Matches.CONFIG).nextState();
        return s;
    }

    @Test
    void everyFormationPlaysAFullValidMatch() {
        for (FormationId f : FormationId.values()) {
            MatchState s = play(fixture(f, FormationId.F_4_3_3), MatchState.ROUNDS);
            assertEquals(MatchState.ROUNDS, s.roundIndex(), f.label());
        }
    }

    @Test
    void threeAtTheBackWingBacksDropIntoTheLineWithoutTheBall() {
        ShapePreview.Result withBall = ShapePreview.preview(Archetype.BALANCED, FormationId.F_3_5_2, TeamTactics.defaults(),
                ShapePreview.Scenario.BUILD_UP, Matches.CONFIG);
        ShapePreview.Result without = ShapePreview.preview(Archetype.BALANCED, FormationId.F_3_5_2, TeamTactics.defaults(),
                ShapePreview.Scenario.DEFENDING, Matches.CONFIG);
        MatchState s = fixture(FormationId.F_3_5_2, FormationId.F_4_3_3);
        String wingBack = inSlot(s, TeamId.BLUE, 1).id();
        String centreBack = inSlot(s, TeamId.BLUE, 5).id();
        assertEquals(Position.WB, inSlot(s, TeamId.BLUE, 1).position());
        int ahead = x(withBall, wingBack) - x(withBall, centreBack);
        int level = x(without, wingBack) - x(without, centreBack);
        assertTrue(ahead > 800, "with the ball he plays in midfield, " + ahead + " ahead of the centre-back");
        assertTrue(Math.abs(level) < 500, "without it he joins the back line, " + level + " from the centre-back");
    }

    private static int x(ShapePreview.Result r, String id) {
        return r.players().stream().filter(t -> t.playerId().equals(id)).findFirst().orElseThrow().x();
    }

    @Test
    void aBackThreeStillLeavesTwoBackAtACorner() {
        MatchState s = fixture(FormationId.F_3_4_3, FormationId.F_4_3_3);
        Sim sim = new Sim(s, s.activeOrders(), Matches.CONFIG);
        sim.setPieceSetup = TeamId.BLUE;
        Positioning.assignTargets(sim);
        List<Body> back = sim.team(TeamId.BLUE).stream().filter(b -> !b.keeper() && Pitch.rel(TeamId.BLUE, b.targetX) < 6000).toList();
        assertEquals(2, back.size());
        assertTrue(back.stream().allMatch(b -> b.position() == Position.WB));
        assertTrue(Math.abs(back.get(0).targetY - back.get(1).targetY) > 1000, "on different spots");
    }

    @Test
    void afterAChangeOfShapeEachPlayerPlaysHisNewSlotsPosition() {
        MatchState s = play(fixture(FormationId.F_4_3_3, FormationId.F_4_3_3), 1);
        ManagerOrders o = s.activeOrders().get(TeamId.BLUE);
        ManagerOrders back3 = new ManagerOrders(FormationId.F_3_5_2, o.tactics(), o.targetedOrder());
        RoundResult r = RoundSimulator.simulateRound(s, Map.of(TeamId.BLUE, back3), Matches.CONFIG);
        PlayerState leftBack = inSlot(s, TeamId.BLUE, 1);
        PlayerState wingBack = inSlot(r.nextState(), TeamId.BLUE, 1);
        assertEquals(leftBack.id(), wingBack.id());
        assertEquals(Position.WB, wingBack.position());
        assertEquals(Position.FB, wingBack.naturalPosition());
        assertEquals(leftBack.attributes(), wingBack.attributes());
        assertEquals(Position.CB, inSlot(r.nextState(), TeamId.BLUE, 5).position());
    }

    @Test
    void movingPlayersBetweenSlotsMidMatchSwapsTheirPositions() {
        MatchState s = play(fixture(FormationId.F_4_3_3, FormationId.F_4_3_3), 2);
        List<String> lineup = new ArrayList<>(side(s, TeamId.BLUE).stream().map(PlayerState::id).toList());
        Collections.swap(lineup, 1, 9);
        MatchState next = RoundSimulator.simulateRound(s, Map.of(TeamId.BLUE, orders(s, TeamId.BLUE, List.of(), lineup)),
                Matches.CONFIG).nextState();
        assertEquals(lineup.get(1), inSlot(next, TeamId.BLUE, 1).id());
        assertEquals(Position.FB, inSlot(next, TeamId.BLUE, 1).position());
        assertEquals(Position.ST, inSlot(next, TeamId.BLUE, 9).position());
        assertEquals(null, next.activeOrders().blue().lineup(), "a move is made once");
    }

    @Test
    void aSubstituteTakesTheSlotAndIsAnnouncedPublicly() {
        MatchState s = play(fixture(FormationId.F_4_3_3, FormationId.F_4_4_2), 3);
        PlayerState striker = inSlot(s, TeamId.BLUE, 9);
        Bench bench = s.benches().blue();
        String sub = bench.players().stream().filter(p -> p.position() == Position.ST).findFirst().orElseThrow().id();
        RoundResult r = RoundSimulator.simulateRound(s,
                Map.of(TeamId.BLUE, orders(s, TeamId.BLUE, List.of(new Substitution(striker.id(), sub)), null)), Matches.CONFIG);
        MatchEvent first = r.events().get(0);
        assertEquals(EventType.SUBSTITUTION, first.type());
        assertEquals(sub, first.actorId());
        assertEquals(striker.id(), first.evidence().get("outId"));
        assertTrue(first.reasonCodes().contains("SUBSTITUTION"));
        MatchState next = r.nextState();
        assertEquals(sub, inSlot(next, TeamId.BLUE, 9).id());
        assertFalse(next.players().stream().anyMatch(p -> p.id().equals(striker.id())));
        assertEquals(1, next.benches().blue().used());
        assertEquals(1, next.benches().blue().windows());
        assertEquals(bench.players().size() - 1, next.benches().blue().players().size());
        assertTrue(next.activeOrders().blue().substitutions().isEmpty(), "a substitution is made once");
        // He has played a round from a full tank; the man he replaced had played three.
        assertTrue(inSlot(next, TeamId.BLUE, 9).energy() > striker.energy());
    }

    @Test
    void substitutionRulesAreEnforced() {
        MatchState kickoff = fixture(FormationId.F_4_3_3, FormationId.F_4_3_3);
        List<Bench.Player> bench = kickoff.benches().blue().players();
        String keeperSub = bench.get(0).id();
        String cbSub = bench.get(1).id();
        String keeper = inSlot(kickoff, TeamId.BLUE, 0).id();
        String cb = inSlot(kickoff, TeamId.BLUE, 2).id();
        assertThrows(IllegalArgumentException.class, () -> RoundSimulator.simulateRound(kickoff,
                Map.of(TeamId.BLUE, orders(kickoff, TeamId.BLUE, List.of(new Substitution(cb, cbSub)), null)), Matches.CONFIG),
                "not before kick-off");
        MatchState s = play(kickoff, 1);
        assertThrows(IllegalArgumentException.class, () -> RoundSimulator.simulateRound(s,
                Map.of(TeamId.BLUE, orders(s, TeamId.BLUE, List.of(new Substitution(cb, keeperSub)), null)), Matches.CONFIG),
                "keeper for keeper only");
        assertThrows(IllegalArgumentException.class, () -> RoundSimulator.simulateRound(s,
                Map.of(TeamId.BLUE, orders(s, TeamId.BLUE, List.of(new Substitution(cb, "RED-COUNTER-12")), null)), Matches.CONFIG),
                "only from his own bench");
        MatchState after = RoundSimulator.simulateRound(s,
                Map.of(TeamId.BLUE, orders(s, TeamId.BLUE, List.of(new Substitution(cb, cbSub)), null)), Matches.CONFIG).nextState();
        assertThrows(IllegalArgumentException.class, () -> RoundSimulator.simulateRound(after,
                Map.of(TeamId.BLUE, orders(after, TeamId.BLUE, List.of(new Substitution(cbSub, cb)), null)), Matches.CONFIG),
                "no return");
    }

    @Test
    void atMostFiveSubstitutionsInThreeWindowsPlusHalfTime() {
        MatchState s = play(fixture(FormationId.F_4_3_3, FormationId.F_4_3_3), 1);
        List<Bench.Player> bench = s.benches().blue().players();
        // Rounds 2, 3 and 4 use the three windows; half-time (round 6) is free; round 7 has none left.
        int[] slots = {2, 3, 1, 9, 6};
        int b = 1;
        for (int round = 1; round < 7; round++) {
            if (round == 4) {
                s = play(s, 1);
                continue;
            }
            if (round < 4 || round == 5) {
                MatchState at = s;
                String out = inSlot(at, TeamId.BLUE, slots[b - 1]).id();
                String in = bench.get(b).id();
                s = RoundSimulator.simulateRound(at, Map.of(TeamId.BLUE, orders(at, TeamId.BLUE,
                        List.of(new Substitution(out, in)), null)), Matches.CONFIG).nextState();
                b++;
            } else {
                MatchState at = s;
                String out = inSlot(at, TeamId.BLUE, 7).id();
                assertThrows(IllegalArgumentException.class, () -> RoundSimulator.simulateRound(at, Map.of(TeamId.BLUE,
                        orders(at, TeamId.BLUE, List.of(new Substitution(out, bench.get(5).id())), null)), Matches.CONFIG));
            }
        }
        assertEquals(4, s.benches().blue().used());
        assertEquals(3, s.benches().blue().windows());
    }

    @Test
    void anOrderOnAPlayerWhoComesOffFollowsHisReplacement() {
        MatchState start = fixture(FormationId.F_4_3_3, FormationId.F_4_3_3);
        String striker = inSlot(start, TeamId.BLUE, 9).id();
        ManagerOrders red = start.activeOrders().red().withTargetedOrder(new TargetedOrder.MarkPlayer(striker));
        MatchState s = RoundSimulator.simulateRound(start, Map.of(TeamId.RED, red), Matches.CONFIG).nextState();
        String sub = s.benches().blue().players().stream().filter(p -> p.position() == Position.ST).findFirst().orElseThrow().id();
        MatchState next = RoundSimulator.simulateRound(s,
                Map.of(TeamId.BLUE, orders(s, TeamId.BLUE, List.of(new Substitution(striker, sub)), null)), Matches.CONFIG).nextState();
        assertEquals(new TargetedOrder.MarkPlayer(sub), next.activeOrders().red().targetedOrder());
    }

    @Test
    void theBenchCanStartAndTheStarterSitsOut() {
        List<String> lineup = new ArrayList<>(Squads.createTeam(TeamId.BLUE, Archetype.BALANCED, FormationId.F_3_5_2)
                .stream().map(PlayerState::id).toList());
        String benchStriker = Squads.benchOf(TeamId.BLUE, Archetype.BALANCED).stream()
                .filter(p -> p.position() == Position.ST).findFirst().orElseThrow().id();
        String starter = lineup.set(9, benchStriker);
        Squads.Side side = Squads.createSide(TeamId.BLUE, Archetype.BALANCED, FormationId.F_3_5_2, lineup);
        assertEquals(benchStriker, side.players().get(9).id());
        assertTrue(side.bench().players().stream().anyMatch(p -> p.id().equals(starter)));
        assertEquals(Squads.BENCH.size(), side.bench().players().size());
    }
}
