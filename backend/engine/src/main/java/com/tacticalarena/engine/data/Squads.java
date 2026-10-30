package com.tacticalarena.engine.data;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.Ball;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.KeeperAttributes;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.OutfieldAttributes;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.pitch.FormationSlot;
import com.tacticalarena.engine.pitch.Formations;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** Three fixed fictional squads (D-010). Relative squad strength has NOT been validated. */
public final class Squads {
    public static final String ENGINE_VERSION = "0.7.3-zone-v0";

    private static final Map<Archetype, List<String>> NAMES = new EnumMap<>(Map.of(
            Archetype.BALANCED, List.of("N. Grant", "A. Keller", "S. Mendes", "D. Fischer", "M. Duarte", "I. Rahman",
                    "L. Novak", "F. Costa", "P. Hale", "C. Moreno", "R. Vale"),
            Archetype.POSSESSION, List.of("L. Rami", "A. Meier", "D. Kovac", "R. Santos", "T. Moreau", "Y. Silva",
                    "M. Fischer", "K. Park", "S. Almeida", "A. Leone", "O. Reyes"),
            Archetype.COUNTER, List.of("J. Hayes", "E. Brooks", "M. Iqbal", "N. Mensah", "P. Han", "D. Grant",
                    "V. Cole", "A. Vega", "C. Ortiz", "R. Novak", "F. Bello")));

    private static final Map<Position, OutfieldAttributes> BASE = new EnumMap<>(Map.of(
            Position.CB, new OutfieldAttributes(60, 65, 61, 35, 83, 75, 80),
            Position.FB, new OutfieldAttributes(77, 69, 68, 46, 73, 81, 62),
            Position.DM, new OutfieldAttributes(67, 81, 78, 53, 79, 79, 68),
            Position.CM, new OutfieldAttributes(68, 81, 79, 65, 64, 77, 60),
            Position.AM, new OutfieldAttributes(73, 82, 85, 72, 40, 73, 50),
            Position.W, new OutfieldAttributes(85, 67, 79, 73, 39, 79, 52),
            Position.ST, new OutfieldAttributes(79, 59, 76, 84, 31, 75, 74)));

    private static final Map<Archetype, KeeperAttributes> KEEPERS = new EnumMap<>(Map.of(
            Archetype.BALANCED, new KeeperAttributes(80, 72, 79),
            Archetype.POSSESSION, new KeeperAttributes(75, 84, 78),
            Archetype.COUNTER, new KeeperAttributes(83, 64, 80)));

    /** Additive modifiers: pace, passing, ballControl, finishing, defending, stamina, heading. */
    private static final Map<Archetype, OutfieldAttributes> MODIFIERS = new EnumMap<>(Map.of(
            Archetype.BALANCED, new OutfieldAttributes(0, 0, 0, 0, 0, 0, 0),
            Archetype.POSSESSION, new OutfieldAttributes(-2, 13, 6, -2, 0, 0, 0),
            Archetype.COUNTER, new OutfieldAttributes(1, -3, -3, 1, 0, 3, 0)));

    private Squads() {
    }

    private static int bounded(int v) {
        return Math.max(1, Math.min(100, v));
    }

    private static OutfieldAttributes outfield(Position position, Archetype archetype) {
        OutfieldAttributes b = BASE.get(position);
        OutfieldAttributes m = MODIFIERS.get(archetype);
        return new OutfieldAttributes(bounded(b.pace() + m.pace()), bounded(b.passing() + m.passing()),
                bounded(b.ballControl() + m.ballControl()), bounded(b.finishing() + m.finishing()),
                bounded(b.defending() + m.defending()), bounded(b.stamina() + m.stamina()),
                bounded(b.heading() + m.heading()));
    }

    public static List<PlayerState> createTeam(TeamId team, Archetype archetype, FormationId formation) {
        return createTeam(team, archetype, formation, null);
    }

    /**
     * The squad generated for {@code formation} (one player built for each slot), then placed by {@code lineup}: the
     * ids in slot order, keeper first (D-089). A player moved to another slot plays that slot's position and role with
     * his own attributes and keeps his {@code naturalPosition}. A null lineup keeps everyone in his own slot.
     *
     * @throws IllegalArgumentException if the lineup is not the side's eleven, each once, with the keeper in goal
     */
    public static List<PlayerState> createTeam(TeamId team, Archetype archetype, FormationId formation, List<String> lineup) {
        List<FormationSlot> slots = Formations.slots(formation);
        List<PlayerState> pool = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            FormationSlot s = slots.get(i);
            FormationSlot o = Formations.orient(s, team);
            pool.add(new PlayerState(team + "-" + archetype + "-" + (i + 1), NAMES.get(archetype).get(i), team,
                    s.position(), i, s.role(), o.zone(), o.x(), o.y(), 10000,
                    s.position() == Position.GK ? KEEPERS.get(archetype) : outfield(s.position(), archetype)));
        }
        if (lineup == null) return pool;
        Map<String, PlayerState> byId = new HashMap<>();
        for (PlayerState p : pool) byId.put(p.id(), p);
        if (lineup.size() != slots.size()) throw new IllegalArgumentException(team + " lineup must name all " + slots.size() + " players");
        if (new HashSet<>(lineup).size() != lineup.size()) throw new IllegalArgumentException(team + " lineup names a player twice");
        for (String id : lineup) {
            if (!byId.containsKey(id)) throw new IllegalArgumentException(team + " lineup names " + id + ", who is not in this squad and formation");
        }
        if (!byId.get(lineup.get(0)).isGoalkeeper()) throw new IllegalArgumentException(team + " lineup must keep the goalkeeper in goal");
        List<PlayerState> players = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            PlayerState p = byId.get(lineup.get(i));
            PlayerState slot = pool.get(i);
            players.add(new PlayerState(p.id(), p.name(), team, slot.position(), i, slot.role(), slot.zone(), slot.x(), slot.y(),
                    p.energy(), p.attributes(), p.naturalPosition()));
        }
        return players;
    }

    /** @param blueLineup ids in slot order (D-089), or null for everyone in his own slot; likewise {@code redLineup} */
    public record FixtureOptions(Archetype blueSquad, Archetype redSquad, FormationId blueFormation,
                                 FormationId redFormation, long seed, List<String> blueLineup, List<String> redLineup) {
        public FixtureOptions(Archetype blueSquad, Archetype redSquad, FormationId blueFormation, FormationId redFormation, long seed) {
            this(blueSquad, redSquad, blueFormation, redFormation, seed, null, null);
        }

        public static FixtureOptions defaults() {
            return new FixtureOptions(Archetype.POSSESSION, Archetype.COUNTER, FormationId.F_4_3_3,
                    FormationId.F_4_4_2, 12345);
        }

        public FixtureOptions withSeed(long newSeed) {
            return new FixtureOptions(blueSquad, redSquad, blueFormation, redFormation, newSeed, blueLineup, redLineup);
        }
    }

    public static MatchState createFixture() {
        return createFixture(FixtureOptions.defaults());
    }

    public static MatchState createFixture(FixtureOptions o) {
        List<PlayerState> players = new ArrayList<>(createTeam(TeamId.BLUE, o.blueSquad(), o.blueFormation(), o.blueLineup()));
        players.addAll(createTeam(TeamId.RED, o.redSquad(), o.redFormation(), o.redLineup()));
        return new MatchState(ENGINE_VERSION, EngineBalanceConfig.defaults().version(), 0, 0, PerTeam.of(0, 0),
                new Ball(5000, 5000, null), null, players,
                PerTeam.of(ManagerOrders.defaults(o.blueFormation()), ManagerOrders.defaults(o.redFormation())),
                firstHalfKickoff(o.seed()), o.seed() & 0xFFFFFFFFL);
    }

    /**
     * Coin toss derived from the seed (D-050) without touching the match RNG. Uses the MurmurHash3 finaliser because
     * Mulberry32's first output is correlated across nearby seeds.
     */
    static TeamId firstHalfKickoff(long seed) {
        int h = (int) seed;
        h ^= h >>> 16;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        h *= 0xC2B2AE35;
        h ^= h >>> 16;
        return (h & 1) == 0 ? TeamId.BLUE : TeamId.RED;
    }
}
