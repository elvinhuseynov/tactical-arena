package com.tacticalarena.engine.data;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.Ball;
import com.tacticalarena.engine.model.Bench;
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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Three fixed fictional squads (D-010). Relative squad strength has NOT been validated. */
public final class Squads {
    public static final String ENGINE_VERSION = "0.8.0-zone-v0";

    private static final Map<Archetype, List<String>> NAMES = new EnumMap<>(Map.of(
            Archetype.BALANCED, List.of("N. Garner", "A. Keller", "S. Mendes", "D. Fontaine", "M. Duarte", "I. Rahman",
                    "L. Mazur", "F. Costa", "P. Hale", "C. Moreno", "R. Vale"),
            Archetype.POSSESSION, List.of("L. Rami", "A. Meier", "D. Kovac", "R. Santos", "T. Moreau", "Y. Silva",
                    "M. Fischer", "K. Park", "S. Almeida", "A. Leone", "O. Reyes"),
            Archetype.COUNTER, List.of("J. Hayes", "E. Brooks", "M. Iqbal", "N. Mensah", "P. Han", "D. Grant",
                    "V. Cole", "A. Vega", "C. Ortiz", "R. Novak", "F. Bello")));

    /**
     * Red's names when both sides field the same squad, so a mirror match never shows two players of the same name.
     * Names are display only: ids, attributes and results are the same either way. Every surname across all lists is
     * unique, so the surname shown on a pitch token always tells the players apart.
     */
    private static final Map<Archetype, List<String>> MIRROR_NAMES = new EnumMap<>(Map.of(
            Archetype.BALANCED, List.of("E. Larsen", "T. Nwosu", "R. Herrera", "K. Dahl", "P. Lemaire", "A. Farouk",
                    "J. Varga", "M. Pereira", "S. Holt", "D. Castillo", "L. Byrne"),
            Archetype.POSSESSION, List.of("B. Sorensen", "C. Akande", "E. Vidal", "G. Horvat", "H. Bauer", "I. Moreira",
                    "J. Hedlund", "K. Yilmaz", "L. Ferraro", "N. Okoro", "O. Strand"),
            Archetype.COUNTER, List.of("A. Doyle", "B. Kariuki", "C. Lund", "D. Sousa", "E. Petit", "F. Engel",
                    "G. Barros", "H. Otieno", "I. Romero", "J. Falk", "K. Mwangi")));

    /** Substitutes (D-094), one per {@link #BENCH} position and in that order. */
    private static final Map<Archetype, List<String>> BENCH_NAMES = new EnumMap<>(Map.of(
            Archetype.BALANCED, List.of("T. Okafor", "B. Lindqvist", "G. Ferreira", "H. Sato", "J. Wright", "K. Petrov",
                    "E. Martin"),
            Archetype.POSSESSION, List.of("V. Ruiz", "I. Berg", "M. Laurent", "O. Diaz", "S. Kim", "N. Ivanov",
                    "J. Weber"),
            Archetype.COUNTER, List.of("G. Adeyemi", "L. Brandt", "T. Rossi", "W. Clarke", "Z. Haddad", "P. Moretti",
                    "S. Quinn")));

    /** Red's substitutes in a mirror match; see {@link #MIRROR_NAMES}. */
    private static final Map<Archetype, List<String>> MIRROR_BENCH_NAMES = new EnumMap<>(Map.of(
            Archetype.BALANCED, List.of("F. Osei", "G. Nyberg", "H. Navarro", "I. Tanaka", "J. Kowal", "C. Dumont",
                    "R. Abbott"),
            Archetype.POSSESSION, List.of("P. Galvan", "Q. Hassan", "R. Nilsen", "S. Duval", "T. Kaya", "U. Novotny",
                    "V. Crespo"),
            Archetype.COUNTER, List.of("L. Rocha", "M. Wolff", "N. Fournier", "O. Lucas", "P. Sandoval", "Q. Ahmed",
                    "R. Kerr")));

    /** Every side's bench: one substitute for each unit of the team, rated like a starter in that position. */
    public static final List<Position> BENCH = List.of(Position.GK, Position.CB, Position.FB, Position.WB, Position.CM,
            Position.W, Position.ST);

    private static final Map<Position, OutfieldAttributes> BASE = new EnumMap<>(Map.of(
            Position.CB, new OutfieldAttributes(60, 65, 61, 35, 83, 75, 80),
            Position.FB, new OutfieldAttributes(77, 69, 68, 46, 73, 81, 62),
            // D-092: quicker and fitter than a full-back, weaker in defence; between FB and W going forward.
            Position.WB, new OutfieldAttributes(82, 70, 72, 48, 66, 84, 56),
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

    public static List<PlayerState> createTeam(TeamId team, Archetype archetype, FormationId formation, List<String> lineup) {
        return createSide(team, archetype, formation, lineup).players();
    }

    /** The eleven on the pitch, in slot order, and the substitutes. */
    public record Side(List<PlayerState> players, Bench bench) {
    }

    /** The side's substitutes before any lineup choice: ids continue after the eleven's ({@code -12} to {@code -18}). */
    public static List<Bench.Player> benchOf(TeamId team, Archetype archetype) {
        return benchOf(team, archetype, false);
    }

    /** As {@link #benchOf(TeamId, Archetype)}, with Red's mirror-match names when {@code mirror} (see {@link #MIRROR_NAMES}). */
    public static List<Bench.Player> benchOf(TeamId team, Archetype archetype, boolean mirror) {
        List<String> names = (mirrored(team, mirror) ? MIRROR_BENCH_NAMES : BENCH_NAMES).get(archetype);
        List<Bench.Player> bench = new ArrayList<>();
        for (int i = 0; i < BENCH.size(); i++) {
            Position p = BENCH.get(i);
            bench.add(new Bench.Player(team + "-" + archetype + "-" + (12 + i), names.get(i), p,
                    p == Position.GK ? KEEPERS.get(archetype) : outfield(p, archetype)));
        }
        return bench;
    }

    /**
     * The squad generated for {@code formation} (one player built for each slot) and its bench, then placed by
     * {@code lineup}: eleven ids in slot order, keeper first, from the eleven and the bench (D-089, D-094). A player put in
     * a slot plays that slot's position and role with his own attributes and keeps his {@code naturalPosition}; whoever
     * is left out starts on the bench. A null lineup keeps everyone in his own slot.
     *
     * @throws IllegalArgumentException if the lineup is not eleven of the squad, each once, with a keeper in goal
     */
    public static Side createSide(TeamId team, Archetype archetype, FormationId formation, List<String> lineup) {
        return createSide(team, archetype, formation, lineup, false);
    }

    /** As {@link #createSide(TeamId, Archetype, FormationId, List)}; {@code mirror}: both sides field this squad. */
    public static Side createSide(TeamId team, Archetype archetype, FormationId formation, List<String> lineup, boolean mirror) {
        List<String> names = (mirrored(team, mirror) ? MIRROR_NAMES : NAMES).get(archetype);
        List<FormationSlot> slots = Formations.slots(formation);
        List<PlayerState> pool = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            FormationSlot s = slots.get(i);
            FormationSlot o = Formations.orient(s, team);
            pool.add(new PlayerState(team + "-" + archetype + "-" + (i + 1), names.get(i), team,
                    s.position(), i, s.role(), o.zone(), o.x(), o.y(), 10000,
                    s.position() == Position.GK ? KEEPERS.get(archetype) : outfield(s.position(), archetype)));
        }
        List<Bench.Player> bench = benchOf(team, archetype, mirror);
        if (lineup == null) return new Side(pool, new Bench(bench, 0, 0));
        Map<String, Bench.Player> byId = new LinkedHashMap<>();
        for (PlayerState p : pool) byId.put(p.id(), new Bench.Player(p.id(), p.name(), p.naturalPosition(), p.attributes()));
        for (Bench.Player p : bench) byId.put(p.id(), p);
        if (lineup.size() != slots.size()) throw new IllegalArgumentException(team + " lineup must name all " + slots.size() + " players");
        if (new HashSet<>(lineup).size() != lineup.size()) throw new IllegalArgumentException(team + " lineup names a player twice");
        for (String id : lineup) {
            if (!byId.containsKey(id)) throw new IllegalArgumentException(team + " lineup names " + id + ", who is not in this squad and formation");
        }
        if (!byId.get(lineup.get(0)).isGoalkeeper()) throw new IllegalArgumentException(team + " lineup must keep the goalkeeper in goal");
        for (int i = 1; i < lineup.size(); i++) {
            if (byId.get(lineup.get(i)).isGoalkeeper()) throw new IllegalArgumentException(team + " lineup must keep the goalkeeper in goal");
        }
        List<PlayerState> players = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            Bench.Player p = byId.get(lineup.get(i));
            PlayerState slot = pool.get(i);
            players.add(new PlayerState(p.id(), p.name(), team, slot.position(), i, slot.role(), slot.zone(), slot.x(), slot.y(),
                    10000, p.attributes(), p.position()));
        }
        Set<String> starting = new HashSet<>(lineup);
        List<Bench.Player> left = byId.values().stream().filter(p -> !starting.contains(p.id())).toList();
        return new Side(players, new Bench(left, 0, 0));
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

    /** Only Red is renamed in a mirror match, so Blue's names never depend on the opponent. */
    private static boolean mirrored(TeamId team, boolean mirror) {
        return mirror && team == TeamId.RED;
    }

    public static MatchState createFixture(FixtureOptions o) {
        boolean mirror = o.blueSquad() == o.redSquad();
        Side blue = createSide(TeamId.BLUE, o.blueSquad(), o.blueFormation(), o.blueLineup(), mirror);
        Side red = createSide(TeamId.RED, o.redSquad(), o.redFormation(), o.redLineup(), mirror);
        List<PlayerState> players = new ArrayList<>(blue.players());
        players.addAll(red.players());
        return new MatchState(ENGINE_VERSION, EngineBalanceConfig.defaults().version(), 0, 0, PerTeam.of(0, 0),
                new Ball(5000, 5000, null), null, players,
                PerTeam.of(ManagerOrders.defaults(o.blueFormation()), ManagerOrders.defaults(o.redFormation())),
                firstHalfKickoff(o.seed()), o.seed() & 0xFFFFFFFFL, null, PerTeam.of(blue.bench(), red.bench()));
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
