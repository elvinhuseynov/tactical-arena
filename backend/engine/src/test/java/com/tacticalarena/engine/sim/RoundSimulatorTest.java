package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.MatchPhase;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TA-013: determinism, time structure, invariants, shot ancestry, persistence and confidentiality. */
class RoundSimulatorTest {
    private static final Set<String> PUBLIC_EVIDENCE_KEYS = Set.of("passType", "lengthMeters", "forwardMeters",
            "passerPressure", "laneOpenness", "receiverPressure", "completed", "offside", "depthBehindLineMeters",
            "raceMarginMeters", "zone", "carryType", "pressure", "nearestDefenderMeters", "meters", "lostBand",
            "regainBand", "distanceMeters", "lateralMeters", "chanceQuality", "secondsSinceRegain", "outcome", "held",
            "scoreBlue", "scoreRed", "restart", "energy", "blockers", "outlet", "outOfPlay", "setPiece", "header", "deflected", "parriedOut", "foul", "aerialDuel", "headerWon", "accuracy", "headerWinProbability");

    @Test
    void sameInputsGiveIdenticalMatchesAndSeedsMatter() {
        List<RoundResult> a = Matches.fullMatch(7);
        List<RoundResult> b = Matches.fullMatch(7);
        assertEquals(a, b);
        assertNotEquals(a.get(0).events(), Matches.fullMatch(8).get(0).events());
    }

    @Test
    void tenRoundsOfNineMinutesWithHalftimeAtFortyFive() {
        MatchState state = Matches.mirroredFixture(11);
        for (int r = 1; r <= MatchState.ROUNDS; r++) {
            state = RoundSimulator.simulateRound(state, Map.of(), Matches.CONFIG).nextState();
            assertEquals(r * MatchState.ROUND_SECONDS, state.simulatedSecond());
            assertEquals(r, state.roundIndex());
            if (r == 5) assertEquals(MatchPhase.HALF_TIME, state.phase());
        }
        assertEquals(MatchPhase.FULL_TIME, state.phase());
        MatchState complete = state;
        assertThrows(IllegalStateException.class,
                () -> RoundSimulator.simulateRound(complete, Map.of(), Matches.CONFIG));
    }

    @Test
    void secondHalfStartsWithTheOtherTeamsKickoff() {
        Set<TeamId> firstKickoffs = new HashSet<>();
        for (long seed = 1; seed <= 8; seed++) {
            List<RoundResult> match = Matches.fullMatch(seed);
            MatchEvent first = match.get(0).events().get(0);
            MatchEvent secondHalf = match.get(5).events().get(0);
            assertEquals(List.of("KICKOFF"), first.reasonCodes());
            assertEquals(List.of("KICKOFF"), secondHalf.reasonCodes());
            assertEquals(Matches.mirroredFixture(seed).firstHalfKickoff(), first.teamId());
            assertEquals(first.teamId().opponent(), secondHalf.teamId());
            firstKickoffs.add(first.teamId());
        }
        assertEquals(2, firstKickoffs.size(), "the coin toss should give both teams a first-half kickoff across seeds");
    }

    @Test
    void invariantsHoldEveryRoundAcrossSeeds() {
        for (long seed = 1; seed <= 6; seed++) {
            MatchState before = Matches.mirroredFixture(seed);
            for (RoundResult r : Matches.play(before, Map.of(), MatchState.ROUNDS)) {
                MatchState after = r.nextState();
                assertEquals(22, after.players().size());
                Set<String> ids = new HashSet<>();
                MatchEvent previous = null;
                int[] goals = new int[2];
                for (MatchEvent e : r.events()) {
                    assertTrue(ids.add(e.id()), "duplicate event id " + e.id());
                    assertTrue(e.second() >= before.simulatedSecond() && e.second() <= after.simulatedSecond());
                    if (previous != null) {
                        assertTrue(e.second() >= previous.second() && e.sequence() > previous.sequence(),
                                "events out of order at " + e.id());
                    }
                    if (e.type() == EventType.GOAL) goals[e.teamId().ordinal()]++;
                    if (e.type() == EventType.PASS) {
                        assertTrue(e.evidence().keySet().containsAll(Set.of("passType", "lengthMeters", "forwardMeters",
                                "passerPressure", "laneOpenness", "completed")), "incomplete PASS evidence " + e);
                    }
                    if (e.type() == EventType.SHOT) {
                        assertTrue(e.evidence().keySet().containsAll(Set.of("distanceMeters", "chanceQuality", "pressure",
                                "blockers", "outcome")), "incomplete SHOT evidence " + e);
                    }
                    previous = e;
                }
                assertEquals(before.score().blue() + goals[0], after.score().blue());
                assertEquals(before.score().red() + goals[1], after.score().red());
                for (int i = 0; i < 22; i++) {
                    PlayerState p = after.players().get(i);
                    assertTrue(p.energy() >= 0 && p.energy() <= before.players().get(i).energy(),
                            "energy must stay bounded and never recover: " + p.id());
                }
                r.replay().forEach(f -> f.players().forEach(p ->
                        assertTrue(p.x() >= 0 && p.x() <= 10000 && p.y() >= 0 && p.y() <= 10000)));
                before = after;
            }
        }
    }

    @Test
    void everyGoalAndSaveHasAShotAncestor() {
        int goalsSeen = 0;
        for (long seed = 1; seed <= 6; seed++) {
            for (RoundResult r : Matches.fullMatch(seed)) {
                Map<String, MatchEvent> byId = new HashMap<>();
                for (MatchEvent e : r.events()) {
                    if (e.type() == EventType.GOAL || e.type() == EventType.SAVE) {
                        MatchEvent shot = byId.get(e.causeEventId());
                        assertNotNull(shot, e.type() + " without earlier shot: " + e.id());
                        assertEquals(EventType.SHOT, shot.type());
                        assertEquals(e.type() == EventType.GOAL ? "GOAL" : "SAVED", shot.evidence().get("outcome"));
                        if (e.type() == EventType.GOAL) {
                            assertEquals(shot.teamId(), e.teamId());
                            assertEquals(shot.actorId(), e.actorId());
                            goalsSeen++;
                        }
                    }
                    byId.put(e.id(), e);
                }
                long shotGoals = r.events().stream()
                        .filter(e -> e.type() == EventType.SHOT && "GOAL".equals(e.evidence().get("outcome"))).count();
                assertEquals(shotGoals, r.events().stream().filter(e -> e.type() == EventType.GOAL).count());
            }
        }
        assertTrue(goalsSeen > 0, "six matches should produce at least one goal");
    }

    @Test
    void playersNeverMoveFasterThanAFootballerCan() {
        EngineBalanceConfig c = Matches.CONFIG;
        double maxSpeed = c.movement().speedBaseMps() + c.movement().speedPaceMps();
        double collect = c.movement().collectSeconds();
        for (long seed = 1; seed <= 6; seed++) {
            for (RoundResult r : Matches.fullMatch(seed)) {
                List<com.tacticalarena.engine.model.ReplayFrame> frames = r.replay();
                for (int i = 1; i < frames.size(); i++) {
                    var before = frames.get(i - 1);
                    var after = frames.get(i);
                    double allowed = maxSpeed * (after.second() - before.second() + collect) + 1;
                    for (int p = 0; p < after.players().size(); p++) {
                        var a = before.players().get(p);
                        var b = after.players().get(p);
                        double moved = com.tacticalarena.engine.pitch.Pitch.meters(a.x(), a.y(), b.x(), b.y());
                        assertTrue(moved <= allowed, b.id() + " moved " + moved + " m by " + after.eventId()
                                + " (allowed " + allowed + " m)");
                    }
                }
            }
        }
    }

    @Test
    void clearingIntoTouchGivesTheOpponentAThrowInOnTheTouchline() {
        int throwIns = 0;
        for (long seed = 1; seed <= 6; seed++) {
            // The whole match as one list: a throw-in still being set up at the end of a round is taken in the next
            // one (D-084), unless the half ends first.
            List<MatchEvent> events = Matches.fullMatch(seed).stream().flatMap(r -> r.events().stream()).toList();
            for (int i = 0; i < events.size(); i++) {
                MatchEvent e = events.get(i);
                if (e.type() != EventType.PASS || !Boolean.TRUE.equals(e.evidence().get("outOfPlay"))) continue;
                MatchEvent restart = events.stream().skip(i + 1).filter(x -> x.type() != EventType.FATIGUE)
                        .findFirst().orElse(null);
                if (restart == null || "KICKOFF".equals(restart.evidence().get("restart"))) continue;
                assertEquals(EventType.RESTART, restart.type());
                assertEquals("THROW_IN", restart.evidence().get("restart"));
                assertEquals(e.teamId().opponent(), restart.teamId());
                assertTrue(restart.from().y() <= 50 || restart.from().y() >= 9950,
                        "throw-in " + restart.id() + " must be on the touchline");
                throwIns++;
            }
        }
        assertTrue(throwIns > 0, "six matches should include at least one clearance into touch");
    }

    @Test
    void possessionSwitchesWithinASingleRoundAndCountersHappen() {
        boolean quickAttack = false;
        for (long seed = 1; seed <= 5; seed++) {
            List<RoundResult> match = Matches.fullMatch(seed);
            RoundResult first = match.get(0);
            assertTrue(first.events().stream().anyMatch(e -> e.type() == EventType.INTERCEPTION));
            assertTrue(first.publicSummary().possessionSeconds().blue() > 0);
            assertTrue(first.publicSummary().possessionSeconds().red() > 0);
            quickAttack |= match.stream().flatMap(r -> r.events().stream())
                    .anyMatch(e -> e.reasonCodes().contains("QUICK_ATTACK_AFTER_REGAIN"));
        }
        assertTrue(quickAttack, "a lost ball should sometimes be punished by a quick shot in the same round");
    }

    @Test
    void submittedOrdersPersistAndOmittedOrdersKeepThePlan() {
        MatchState start = Matches.mirroredFixture(5);
        String redStriker = start.players().stream()
                .filter(p -> p.teamId() == TeamId.RED && p.position() == com.tacticalarena.engine.model.Position.ST)
                .findFirst().orElseThrow().id();
        ManagerOrders blue = new ManagerOrders(start.activeOrders().blue().formation(),
                new TeamTactics(TeamTactics.BuildUp.DIRECT, TeamTactics.DefensivePosture.HIGH,
                        TeamTactics.AttackFocus.LEFT, TeamTactics.DefensiveWidth.NARROW, TeamTactics.AfterRegain.COUNTER),
                new TargetedOrder.MarkPlayer(redStriker));
        List<RoundResult> rounds = Matches.play(start, Map.of(TeamId.BLUE, blue), 3);
        for (RoundResult r : rounds) {
            assertEquals(blue, r.nextState().activeOrders().blue());
            assertEquals(blue, r.privateAudit().ordersUsed().blue());
            assertEquals(start.activeOrders().red(), r.nextState().activeOrders().red());
        }
    }

    @Test
    void rejectsIllegalOrdersAndMismatchedConfig() {
        MatchState start = Matches.mirroredFixture(5);
        ManagerOrders marksOwnPlayer = new ManagerOrders(start.activeOrders().blue().formation(),
                start.activeOrders().blue().tactics(), new TargetedOrder.MarkPlayer(start.players().get(3).id()));
        assertThrows(IllegalArgumentException.class,
                () -> RoundSimulator.simulateRound(start, Map.of(TeamId.BLUE, marksOwnPlayer), Matches.CONFIG));
        EngineBalanceConfig base = Matches.CONFIG;
        EngineBalanceConfig other = new EngineBalanceConfig("balance-other", base.movement(), base.pressing(),
                base.choice(), base.passing(), base.carrying(), base.shooting(), base.stamina(), base.offside(),
                base.timing(), base.keeperProxies(), base.outlets(), base.setPieces(), base.restarts(), base.crossing(),
                base.transitions(), base.recovery(), base.exposure(), base.regainOrders(), base.substitutions(), base.shape());
        assertThrows(IllegalStateException.class, () -> RoundSimulator.simulateRound(start, Map.of(), other));
        assertNotEquals(base.hash(), other.hash());
    }

    @Test
    void publicOutputsNeverCarryOrdersOrRngState() {
        MatchState start = Matches.mirroredFixture(9);
        Map<TeamId, ManagerOrders> orders = Matches.withTactics(start, TeamId.RED,
                t -> new TeamTactics(TeamTactics.BuildUp.DIRECT, TeamTactics.DefensivePosture.HIGH,
                        TeamTactics.AttackFocus.RIGHT, TeamTactics.DefensiveWidth.NARROW, TeamTactics.AfterRegain.COUNTER));
        for (RoundResult r : Matches.play(start, orders, 3)) {
            for (MatchEvent e : r.events()) {
                assertTrue(PUBLIC_EVIDENCE_KEYS.containsAll(e.evidence().keySet()), "non-public evidence in " + e);
            }
            String published = r.events().toString() + r.publicSummary() + r.replay();
            for (String secret : List.of("buildUp", "defensivePosture", "attackFocus", "defensiveWidth",
                    "afterRegain", "targetedOrder", "rngState", "ManagerOrders", String.valueOf(r.privateAudit().rngStateEnd()))) {
                assertTrue(!published.contains(secret), "public output leaks " + secret);
            }
        }
    }
}
