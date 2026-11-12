package com.tacticalarena.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.PublicMatchView;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.pitch.Formations;
import com.tacticalarena.engine.pitch.Pitch;
import com.tacticalarena.engine.rng.Mulberry32;
import com.tacticalarena.engine.tactics.OrderValidator;
import com.tacticalarena.engine.validation.MatchStateValidator;
import com.tacticalarena.engine.validation.PublicProjection;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Week 1 behaviour carried over from the retired TypeScript starter, checked against its golden output. */
class Week1PortTest {
    /** Three BALANCED players renamed after the port so that no two squads share a surname (D-098); display only. */
    private static final java.util.Map<String, String> RENAMED = java.util.Map.of(
            "N. Grant", "N. Garner", "D. Fischer", "D. Fontaine", "L. Novak", "L. Mazur");

    private static JsonNode golden() throws IOException {
        try (InputStream in = Week1PortTest.class.getResourceAsStream("/week1-golden.json")) {
            return new ObjectMapper().readTree(in);
        }
    }

    private static double[] doubles(JsonNode array) {
        double[] out = new double[array.size()];
        for (int i = 0; i < out.length; i++) out[i] = array.get(i).asDouble();
        return out;
    }

    @Test
    void rngIsBitIdenticalToTypeScriptStarter() throws IOException {
        JsonNode rng = golden().get("rng");
        assertArrayEquals(doubles(rng.get("seed2026")), Mulberry32.sequence(2026, 10));
        assertArrayEquals(doubles(rng.get("seed123")), Mulberry32.sequence(123, 3));
        assertArrayEquals(doubles(rng.get("seed0")), Mulberry32.sequence(0, 3));
        assertArrayEquals(doubles(rng.get("seedMax")), Mulberry32.sequence(0xFFFFFFFFL, 3));
        assertEquals(rng.get("stateAfter123").asLong(), Mulberry32.next(123).state());
        assertFalse(Arrays.equals(Mulberry32.sequence(2026, 12), Mulberry32.sequence(2027, 12)));
    }

    @Test
    void fixturesMatchTypeScriptStarter() throws IOException {
        JsonNode fixtures = golden().get("fixtures");
        assertFixture(fixtures.get("POSSESSION:4-3-3|COUNTER:4-4-2"), Squads.createFixture());
        assertFixture(fixtures.get("BALANCED:4-2-3-1|POSSESSION:4-3-3"), Squads.createFixture(new FixtureOptions(
                Archetype.BALANCED, Archetype.POSSESSION, FormationId.F_4_2_3_1, FormationId.F_4_3_3, 12345)));
    }

    private static void assertFixture(JsonNode expected, MatchState state) {
        assertEquals(22, expected.size());
        for (int i = 0; i < 22; i++) {
            JsonNode e = expected.get(i);
            PlayerState p = state.players().get(i);
            assertEquals(e.get("id").asText(), p.id());
            assertEquals(RENAMED.getOrDefault(e.get("name").asText(), e.get("name").asText()), p.name());
            // 4-4-2 and 4-2-3-1 slots may be re-balanced (D-068: 4-4-2 wide players are midfielders); 4-3-3 stays the
            // exact port reference for positions, zones and coordinates.
            if (state.activeOrders().get(p.teamId()).formation() == FormationId.F_4_3_3) {
                assertEquals(e.get("position").asText(), p.position().name(), p.id());
                assertEquals(e.get("lane").asText(), p.zone().lane().name(), p.id());
                assertEquals(e.get("band").asText(), p.zone().band().name(), p.id());
                assertEquals(e.get("x").asInt(), p.x(), p.id());
                assertEquals(e.get("y").asInt(), p.y(), p.id());
            }
            // POSSESSION/COUNTER outfield modifiers were rebalanced in balance-0.4.0 (D-055); the port itself is
            // still proven by the unchanged BALANCED players and every goalkeeper. Heading was added after the port
            // (D-081), so only the Week 1 attributes are compared.
            if (p.id().contains("-BALANCED-") || p.isGoalkeeper()) {
                List<Integer> attrs = new ArrayList<>();
                e.get("attributes").forEach(v -> attrs.add(v.asInt()));
                assertEquals(attrs, p.attributes().values().subList(0, attrs.size()), p.id());
            }
        }
    }

    @Test
    void formationsHaveElevenUniqueSlotsAndOneKeeper() {
        assertDoesNotThrow(Formations::assertLegal);
        assertEquals(20, Formations.ALL_ZONES.size());
        assertEquals(20, new HashSet<>(Formations.ALL_ZONES).size());
    }

    @Test
    void createsTwentyTwoValidIndividualFootballers() {
        for (FormationId[] f : new FormationId[][]{{FormationId.F_4_3_3, FormationId.F_4_4_2},
                {FormationId.F_4_2_3_1, FormationId.F_4_3_3}}) {
            MatchState s = Squads.createFixture(new FixtureOptions(Archetype.BALANCED, Archetype.COUNTER, f[0], f[1], 1));
            assertDoesNotThrow(() -> MatchStateValidator.validate(s));
            assertEquals(22, s.players().stream().map(PlayerState::id).distinct().count());
        }
    }

    @Test
    void redIsRotatedAndZonesStayInTeamFrame() {
        MatchState s = Squads.createFixture();
        PlayerState blueLeftBack = s.players().get(1);
        PlayerState redLeftBack = s.players().get(12);
        assertEquals(blueLeftBack.zone(), redLeftBack.zone());
        assertEquals(Pitch.SIZE - blueLeftBack.x(), redLeftBack.x());
        assertEquals(Pitch.SIZE - blueLeftBack.y(), redLeftBack.y());
        assertEquals(redLeftBack.zone(), Pitch.zoneOf(TeamId.RED, redLeftBack.x(), redLeftBack.y()));
    }

    @Test
    void halftimeAfterFiveOfTenNineMinuteRounds() {
        assertEquals(MatchState.HALF_TIME_SECONDS, MatchState.ROUND_SECONDS * 5);
        assertEquals(MatchState.FULL_TIME_SECONDS, MatchState.ROUND_SECONDS * MatchState.ROUNDS);
    }

    @Test
    void validatesTargetedOrders() {
        MatchState s = Squads.createFixture();
        ManagerOrders blue = s.activeOrders().blue();
        assertDoesNotThrow(() -> OrderValidator.validate(blue, TeamId.BLUE, s));
        String ownPlayer = s.players().get(0).id();
        assertThrows(IllegalArgumentException.class, () -> OrderValidator.validate(
                new ManagerOrders(blue.formation(), blue.tactics(), new TargetedOrder.MarkPlayer(ownPlayer)), TeamId.BLUE, s));
        assertThrows(IllegalArgumentException.class, () -> OrderValidator.validate(
                new ManagerOrders(blue.formation(), blue.tactics(), new TargetedOrder.MarkPlayer("NOBODY")), TeamId.BLUE, s));
        PlayerState redStriker = s.players().stream().filter(p -> p.teamId() == TeamId.RED && p.position() == Position.ST)
                .findFirst().orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> OrderValidator.validate(
                new ManagerOrders(blue.formation(), blue.tactics(), new TargetedOrder.TargetDefender(redStriker.id())), TeamId.BLUE, s));
        PlayerState redCb = s.players().stream().filter(p -> p.teamId() == TeamId.RED && p.position() == Position.CB)
                .findFirst().orElseThrow();
        assertDoesNotThrow(() -> OrderValidator.validate(
                new ManagerOrders(blue.formation(), blue.tactics(), new TargetedOrder.TargetDefender(redCb.id())), TeamId.BLUE, s));
        assertThrows(IllegalArgumentException.class, () -> OrderValidator.validate(
                new ManagerOrders(blue.formation(), new TeamTactics(null, null, null, null, null), TargetedOrder.NONE), TeamId.BLUE, s));
    }

    @Test
    void publicProjectionCannotCarrySecretsByConstruction() {
        List<String> fields = Arrays.stream(PublicMatchView.class.getRecordComponents()).map(RecordComponent::getName).toList();
        assertFalse(fields.contains("activeOrders"));
        assertFalse(fields.contains("rngState"));
        PublicMatchView view = PublicProjection.of(Squads.createFixture());
        assertEquals(22, view.players().size());
        assertEquals(0, view.score().blue());
    }

    @Test
    void rejectsInvalidStates() {
        MatchState s = Squads.createFixture();
        List<PlayerState> players = new ArrayList<>(s.players());
        PlayerState p = players.get(0);
        players.set(0, new PlayerState(p.id(), p.name(), p.teamId(), p.position(), p.slot(), p.role(), p.zone(),
                p.x(), p.y(), -1, p.attributes()));
        MatchState broken = new MatchState(s.engineVersion(), s.balanceVersion(), 0, 0, s.score(), s.ball(), null,
                players, s.activeOrders(), s.firstHalfKickoff(), s.rngState());
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> MatchStateValidator.validate(broken));
        assertEquals("Invalid energy " + p.id(), e.getMessage());
    }
}
