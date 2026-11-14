package com.tacticalarena.api.rooms;

import com.tacticalarena.api.matches.MatchReplay;
import com.tacticalarena.api.matches.MatchService;
import com.tacticalarena.api.matches.MatchSetup;
import com.tacticalarena.api.matches.PlayRequest;
import com.tacticalarena.api.matches.TacticalReveal;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.PublicMatchView;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.policy.MatchRunner.PlayedMatch;
import com.tacticalarena.engine.validation.PublicProjection;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Two managers, one match (D-091). Rooms live in memory: they are lost when the API restarts, and one left idle for
 * {@link #IDLE} is dropped. The server holds both sides' orders, so neither browser ever receives the other's before
 * full time. Each round is played once both sides have sealed orders for it, by replaying the match from kick-off
 * with both order lists (deterministic, as round-by-round play against a bot is).
 */
@Service
public class RoomService {
    /** Defaults for a local machine; a small hosted instance lowers them (see application.properties). */
    static final Duration IDLE = Duration.ofHours(6);
    static final int MAX_ROOMS = 500;
    private static final String CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";

    private final MatchService matches;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Room> rooms = new ConcurrentHashMap<>();

    private final int maxRooms;
    private final Duration idle;
    private final boolean lanAddressesEnabled;

    public RoomService(MatchService matches) {
        this(matches, MAX_ROOMS, IDLE, true);
    }

    /**
     * @param maxRooms            open rooms at once; each holds a whole match in memory
     * @param idle                a room untouched this long is dropped
     * @param lanAddressesEnabled whether {@link #lanAddresses()} reports this machine's private addresses; off on a
     *                            hosted server, whose internal addresses are useless to players and should not leak
     */
    @Autowired
    public RoomService(MatchService matches,
                       @Value("${tactical-arena.rooms.max-open:" + MAX_ROOMS + "}") int maxRooms,
                       @Value("${tactical-arena.rooms.idle:6h}") Duration idle,
                       @Value("${tactical-arena.rooms.lan-addresses:true}") boolean lanAddressesEnabled) {
        if (maxRooms < 1) throw new IllegalArgumentException("tactical-arena.rooms.max-open must be at least 1");
        if (idle.isNegative() || idle.isZero()) throw new IllegalArgumentException("tactical-arena.rooms.idle must be positive");
        this.matches = matches;
        this.maxRooms = maxRooms;
        this.idle = idle;
        this.lanAddressesEnabled = lanAddressesEnabled;
    }

    private static final class Room {
        final String code;
        final long seed;
        final Map<TeamId, String> tokens = new EnumMap<>(TeamId.class);
        final Map<TeamId, RoomSide> sides = new EnumMap<>(TeamId.class);
        final Map<TeamId, List<PlayRequest.RoundOrders>> orders = new EnumMap<>(TeamId.class);
        final Map<TeamId, PlayRequest.RoundOrders> pending = new EnumMap<>(TeamId.class);
        final List<MatchReplay.Round> rounds = new ArrayList<>();
        MatchState kickoff;
        TacticalReveal reveal;
        Instant touched = Instant.now();

        Room(String code, long seed) {
            this.code = code;
            this.seed = seed;
            orders.put(TeamId.BLUE, new ArrayList<>());
            orders.put(TeamId.RED, new ArrayList<>());
        }

        MatchSetup setup() {
            return new MatchSetup(seed, side(TeamId.BLUE), side(TeamId.RED));
        }

        private MatchSetup.SideSetup side(TeamId team) {
            RoomSide s = sides.get(team);
            return new MatchSetup.SideSetup(s.squad(), s.formation(), MatchService.MANUAL, null, null, null, s.lineup());
        }

        RoomView.Phase phase() {
            if (kickoff == null) return RoomView.Phase.WAITING_FOR_OPPONENT;
            return rounds.size() == MatchState.ROUNDS ? RoomView.Phase.FULL_TIME : RoomView.Phase.ORDERS;
        }

        TeamId seat(String token) {
            for (Map.Entry<TeamId, String> e : tokens.entrySet()) {
                if (token != null && MessageDigest.isEqual(e.getValue().getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
                    return e.getKey();
                }
            }
            throw new IllegalArgumentException("This seat token does not belong to room " + code);
        }
    }

    public Seat create(RoomSide side) {
        checkSide(side, TeamId.BLUE);
        dropIdle();
        if (rooms.size() >= maxRooms) throw new IllegalArgumentException("The server has too many open rooms. Try again later");
        String code;
        do {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 6; i++) b.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
            code = b.toString();
        } while (rooms.containsKey(code));
        Room room = new Room(code, random.nextInt(Integer.MAX_VALUE));
        room.sides.put(TeamId.BLUE, side);
        room.tokens.put(TeamId.BLUE, token());
        rooms.put(code, room);
        return new Seat(code, TeamId.BLUE, room.tokens.get(TeamId.BLUE));
    }

    public Seat join(String code, RoomSide side) {
        Room room = room(code);
        synchronized (room) {
            if (room.tokens.containsKey(TeamId.RED)) throw new IllegalArgumentException("Room " + room.code + " is full");
            checkSide(side, TeamId.RED);
            room.sides.put(TeamId.RED, side);
            try {
                room.kickoff = matches.kickoff(room.setup());
            } catch (IllegalArgumentException e) {
                room.sides.remove(TeamId.RED);
                throw e;
            }
            room.tokens.put(TeamId.RED, token());
            room.touched = Instant.now();
            return new Seat(room.code, TeamId.RED, room.tokens.get(TeamId.RED));
        }
    }

    /** @param from first round to include (0 for all); earlier rounds are left out so polling stays light */
    public RoomView view(String code, String token, int from) {
        Room room = room(code);
        synchronized (room) {
            room.touched = Instant.now();
            return view(room, room.seat(token), from);
        }
    }

    /** Seals one manager's orders for the next round; plays it once both sides have sealed. */
    public RoomView seal(String code, String token, PlayRequest.RoundOrders orders) {
        Room room = room(code);
        synchronized (room) {
            TeamId team = room.seat(token);
            room.touched = Instant.now();
            switch (room.phase()) {
                case WAITING_FOR_OPPONENT -> throw new IllegalArgumentException("Both managers must join before orders can be sealed");
                case FULL_TIME -> throw new IllegalArgumentException("The match has finished");
                case ORDERS -> { }
            }
            if (room.pending.containsKey(team)) {
                throw new IllegalArgumentException("Orders for round " + (room.rounds.size() + 1) + " are already sealed");
            }
            matches.validateNext(room.setup(), room.orders.get(TeamId.BLUE), room.orders.get(TeamId.RED), team, orders);
            room.pending.put(team, orders);
            if (room.pending.size() == 2) play(room);
            return view(room, team, 0);
        }
    }

    /** Both plans, only at full time; every manager sees the same reveal. */
    public TacticalReveal reveal(String code, String token) {
        Room room = room(code);
        synchronized (room) {
            room.seat(token);
            if (room.reveal == null) throw new IllegalArgumentException("The reveal is only available at full time");
            return room.reveal;
        }
    }

    private void play(Room room) {
        for (TeamId t : TeamId.values()) room.orders.get(t).add(room.pending.get(t));
        room.pending.clear();
        PlayedMatch match = matches.playBoth(room.setup(), room.orders.get(TeamId.BLUE), room.orders.get(TeamId.RED));
        RoundResult last = match.rounds().get(match.rounds().size() - 1);
        room.rounds.add(new MatchReplay.Round(last.publicSummary(), last.events(), last.broadcast(), PublicProjection.of(last.nextState())));
        if (room.rounds.size() == MatchState.ROUNDS) room.reveal = matches.revealBoth(match);
    }

    private static RoomView view(Room room, TeamId you, int from) {
        PublicMatchView kickoff = room.kickoff == null ? null : PublicProjection.of(room.kickoff);
        List<PlayRequest.RoundOrders> own = new ArrayList<>(room.orders.get(you));
        if (room.pending.containsKey(you)) own.add(room.pending.get(you));
        return new RoomView(room.code, room.phase(), you,
                PerTeam.of(name(room, TeamId.BLUE), name(room, TeamId.RED)),
                PerTeam.of(squad(room, TeamId.BLUE), squad(room, TeamId.RED)),
                PerTeam.of(formation(room, TeamId.BLUE), formation(room, TeamId.RED)), kickoff,
                List.copyOf(room.rounds.subList(Math.max(0, Math.min(from, room.rounds.size())), room.rounds.size())),
                room.rounds.size(), PerTeam.of(room.pending.containsKey(TeamId.BLUE), room.pending.containsKey(TeamId.RED)),
                List.copyOf(own), Squads.ENGINE_VERSION, room.kickoff == null ? null : room.kickoff.balanceVersion(), room.seed);
    }

    private static String name(Room room, TeamId team) {
        RoomSide side = room.sides.get(team);
        return side == null ? null : side.name();
    }

    private static Archetype squad(Room room, TeamId team) {
        RoomSide side = room.sides.get(team);
        return side == null ? null : side.squad();
    }

    private static String formation(Room room, TeamId team) {
        RoomSide side = room.sides.get(team);
        return side == null ? null : side.formation();
    }

    /**
     * This computer's private-network IPv4 addresses, so the host can share a link that works on other devices even
     * when he opened the game as localhost. Wi-Fi and Ethernet interfaces come first; VPN tunnels (point-to-point),
     * loopback and public addresses are left out, and bridges (virtual machines, internet sharing) come last.
     */
    public List<String> lanAddresses() {
        if (!lanAddressesEnabled) return List.of();
        record Found(int rank, String nic, String address) {
        }
        List<Found> out = new ArrayList<>();
        try {
            for (NetworkInterface nic : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!nic.isUp() || nic.isLoopback() || nic.isVirtual() || nic.isPointToPoint()) continue;
                int rank = nic.getName().matches("(en|eth|wlan|wl)\\d+.*") ? 0 : nic.getName().startsWith("bridge") ? 2 : 1;
                for (InetAddress a : Collections.list(nic.getInetAddresses())) {
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) out.add(new Found(rank, nic.getName(), a.getHostAddress()));
                }
            }
        } catch (SocketException e) {
            return List.of();
        }
        return out.stream().sorted(Comparator.comparingInt(Found::rank).thenComparing(Found::nic)).map(Found::address).toList();
    }

    private Room room(String code) {
        Room room = code == null ? null : rooms.get(code.trim().toUpperCase());
        if (room == null) throw new IllegalArgumentException("Room " + code + " does not exist");
        return room;
    }

    /** Name, squad, formation and lineup must be valid on their own; the full fixture is checked when both have joined. */
    private static void checkSide(RoomSide side, TeamId team) {
        if (side == null || side.name() == null || side.name().isBlank() || side.name().strip().length() > 24) {
            throw new IllegalArgumentException("A name of 1 to 24 characters is required");
        }
        if (side.squad() == null) throw new IllegalArgumentException("Both squads are required");
        if (side.formation() == null) throw new IllegalArgumentException("Formation is required");
        Squads.createTeam(team, side.squad(), FormationId.fromLabel(side.formation()), side.lineup());
    }

    private String token() {
        byte[] bytes = new byte[18];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private void dropIdle() {
        Instant cutoff = Instant.now().minus(idle);
        rooms.values().removeIf(r -> r.touched.isBefore(cutoff));
    }
}
