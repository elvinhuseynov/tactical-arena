package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.ReplayFrame;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.model.TeamTactics.AfterRegain;
import com.tacticalarena.engine.model.TeamTactics.AttackFocus;
import com.tacticalarena.engine.model.TeamTactics.BuildUp;
import com.tacticalarena.engine.model.TeamTactics.DefensivePosture;
import com.tacticalarena.engine.model.TeamTactics.DefensiveWidth;
import com.tacticalarena.engine.pitch.Pitch;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Controlled experiments (03_ENGINE_SPEC §9A): change ONE control, keep squads, seeds and everything else equal,
 * and check that observable behaviour moves in the documented direction. These check behaviour, not goals.
 */
class TacticalBehaviourTest {
    private static final int SEEDS = 8;
    private static final int ROUNDS = 3;

    private static List<RoundResult> run(long seed, TeamId team, UnaryOperator<TeamTactics> change) {
        MatchState start = Matches.mirroredFixture(seed);
        return Matches.play(start, Matches.withTactics(start, team, change), ROUNDS);
    }

    private static List<RoundResult> runWithOrders(long seed, TeamId team, Function<MatchState, ManagerOrders> orders) {
        MatchState start = Matches.mirroredFixture(seed);
        return Matches.play(start, Map.of(team, orders.apply(start)), ROUNDS);
    }

    /** Averages a per-match metric over the same paired seeds. */
    private static double average(Function<Long, List<RoundResult>> scenario, Function<List<RoundResult>, Double> metric) {
        double sum = 0;
        for (long seed = 1; seed <= SEEDS; seed++) sum += metric.apply(scenario.apply(seed));
        return sum / SEEDS;
    }

    private static Set<String> ids(List<RoundResult> rounds, TeamId team) {
        return rounds.get(0).nextState().players().stream().filter(p -> p.teamId() == team)
                .filter(p -> !p.isGoalkeeper()).map(PlayerState::id).collect(Collectors.toSet());
    }

    private static List<MatchEvent> events(List<RoundResult> rounds, TeamId team, EventType type) {
        return rounds.stream().flatMap(r -> r.events().stream())
                .filter(e -> e.teamId() == team && e.type() == type).toList();
    }

    private static double num(MatchEvent e, String key) {
        return ((Number) e.evidence().get(key)).doubleValue();
    }

    /** Mean of a per-frame value over all replay frames, for one team's outfield players. */
    private static double perFrame(List<RoundResult> rounds, TeamId team, Function<List<ReplayFrame.PlayerPosition>, Double> f) {
        Set<String> outfield = ids(rounds, team);
        double sum = 0;
        int n = 0;
        for (RoundResult r : rounds) {
            for (ReplayFrame frame : r.replay()) {
                sum += f.apply(frame.players().stream().filter(p -> outfield.contains(p.id())).toList());
                n++;
            }
        }
        return sum / n;
    }

    @Test
    void higherPostureHoldsTheBlockFurtherUpThePitch() {
        Function<List<RoundResult>, Double> blockHeight = rounds -> perFrame(rounds, TeamId.RED,
                ps -> ps.stream().mapToDouble(p -> Pitch.rel(TeamId.RED, p.x())).average().orElseThrow());
        double low = average(s -> run(s, TeamId.RED, t -> Matches.posture(t, DefensivePosture.LOW)), blockHeight);
        double high = average(s -> run(s, TeamId.RED, t -> Matches.posture(t, DefensivePosture.HIGH)), blockHeight);
        assertTrue(high > low + 500, "HIGH block " + high + " should sit well above LOW " + low);
    }

    @Test
    void higherPostureCostsMoreEnergyThroughPressing() {
        Function<List<RoundResult>, Double> energy = rounds -> rounds.get(ROUNDS - 1).nextState().players().stream()
                .filter(p -> p.teamId() == TeamId.RED && !p.isGoalkeeper()).mapToDouble(PlayerState::energy)
                .average().orElseThrow();
        double low = average(s -> run(s, TeamId.RED, t -> Matches.posture(t, DefensivePosture.LOW)), energy);
        double high = average(s -> run(s, TeamId.RED, t -> Matches.posture(t, DefensivePosture.HIGH)), energy);
        assertTrue(high < low, "HIGH energy " + high + " should be below LOW " + low);
    }

    @Test
    void directBuildUpPlaysLongerPassesAndRunsInBehind() {
        Function<List<RoundResult>, Double> length = rounds -> events(rounds, TeamId.BLUE, EventType.PASS).stream()
                .mapToDouble(e -> num(e, "lengthMeters")).average().orElseThrow();
        double shortLen = average(s -> run(s, TeamId.BLUE, t -> Matches.buildUp(t, BuildUp.SHORT)), length);
        double directLen = average(s -> run(s, TeamId.BLUE, t -> Matches.buildUp(t, BuildUp.DIRECT)), length);
        assertTrue(directLen > shortLen + 3, "DIRECT " + directLen + "m vs SHORT " + shortLen + "m");

        // Runs in behind are rarer events, so measure them over full matches.
        Function<List<RoundResult>, Double> through = rounds -> (double) events(rounds, TeamId.BLUE, EventType.PASS)
                .stream().filter(e -> "THROUGH".equals(e.evidence().get("passType"))).count();
        double shortThrough = 0;
        double directThrough = 0;
        for (long seed = 1; seed <= 12; seed++) {
            MatchState start = Matches.mirroredFixture(seed);
            shortThrough += through.apply(Matches.play(start, Matches.withTactics(start, TeamId.BLUE,
                    t -> Matches.buildUp(t, BuildUp.SHORT)), MatchState.ROUNDS));
            directThrough += through.apply(Matches.play(start, Matches.withTactics(start, TeamId.BLUE,
                    t -> Matches.buildUp(t, BuildUp.DIRECT)), MatchState.ROUNDS));
        }
        assertTrue(directThrough > shortThrough, "DIRECT through balls " + directThrough + " vs SHORT " + shortThrough);
    }

    @Test
    void narrowWidthCompressesTheDefensiveShape() {
        Function<List<RoundResult>, Double> spread = rounds -> perFrame(rounds, TeamId.RED, ps -> {
            double mean = ps.stream().mapToDouble(ReplayFrame.PlayerPosition::y).average().orElseThrow();
            return Math.sqrt(ps.stream().mapToDouble(p -> (p.y() - mean) * (p.y() - mean)).average().orElseThrow());
        });
        double narrow = average(s -> run(s, TeamId.RED, t -> Matches.width(t, DefensiveWidth.NARROW)), spread);
        double wide = average(s -> run(s, TeamId.RED, t -> Matches.width(t, DefensiveWidth.WIDE)), spread);
        assertTrue(narrow < wide - 100, "NARROW spread " + narrow + " should be below WIDE " + wide);
    }

    @Test
    void attackingFocusShiftsWhereTheBallIsPlayed() {
        Function<List<RoundResult>, Double> leftShare = rounds -> {
            List<MatchEvent> passes = events(rounds, TeamId.BLUE, EventType.PASS).stream()
                    .filter(e -> Boolean.TRUE.equals(e.evidence().get("completed"))).toList();
            return passes.stream().filter(e -> Pitch.rel(TeamId.BLUE, e.to().y()) < 4000).count() / (double) passes.size();
        };
        double left = average(s -> run(s, TeamId.BLUE, t -> Matches.focus(t, AttackFocus.LEFT)), leftShare);
        double right = average(s -> run(s, TeamId.BLUE, t -> Matches.focus(t, AttackFocus.RIGHT)), leftShare);
        assertTrue(left > right + 0.05, "LEFT focus left-lane share " + left + " vs RIGHT " + right);
    }

    @Test
    void counterAfterRegainPlaysForwardSooner() {
        Function<List<RoundResult>, Double> forward = rounds -> {
            List<Double> gains = new ArrayList<>();
            for (RoundResult r : rounds) {
                int regainedAt = Integer.MIN_VALUE;
                for (MatchEvent e : r.events()) {
                    boolean blueRegain = (e.type() == EventType.INTERCEPTION || e.type() == EventType.TURNOVER)
                            && e.teamId() == TeamId.BLUE;
                    if (blueRegain) regainedAt = e.second();
                    else if (e.type() == EventType.PASS && e.teamId() == TeamId.BLUE && e.second() - regainedAt <= 12) {
                        gains.add(num(e, "forwardMeters"));
                    }
                }
            }
            return gains.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
        };
        double secure = average(s -> run(s, TeamId.BLUE, t -> Matches.regain(t, AfterRegain.SECURE)), forward);
        double counter = average(s -> run(s, TeamId.BLUE, t -> Matches.regain(t, AfterRegain.COUNTER)), forward);
        assertTrue(counter > secure + 1, "COUNTER forward gain " + counter + "m vs SECURE " + secure + "m");
    }

    @Test
    void markingTheStrikerCutsThePassesAndShotsHeGets() {
        // One fixed marker stays goal-side of the striker while he is in the own half and on the leash (D-077); the
        // striker no longer drifts away for free (D-081), so fewer passes reach him and he shoots less. The cost is the
        // marker's empty zone, which the sweep and marking suites measure.
        Function<MatchState, String> redStriker = s -> s.players().stream()
                .filter(p -> p.teamId() == TeamId.RED && p.position() == Position.ST).findFirst().orElseThrow().id();
        int[] free = new int[2];
        int[] marked = new int[2];
        for (long seed = 1; seed <= 60; seed++) {
            MatchState start = Matches.mirroredFixture(seed);
            String target = redStriker.apply(start);
            ManagerOrders blue = start.activeOrders().blue();
            count(Matches.play(start, Map.of(), MatchState.ROUNDS), target, free);
            count(Matches.play(start, Map.of(TeamId.BLUE, new ManagerOrders(blue.formation(), blue.tactics(),
                    new TargetedOrder.MarkPlayer(target))), MatchState.ROUNDS), target, marked);
        }
        assertTrue(marked[0] < free[0] * 0.8, "marked striker received " + marked[0] + " passes vs " + free[0] + " free");
        assertTrue(marked[1] < free[1] * 0.95, "marked striker took " + marked[1] + " shots vs " + free[1] + " free");
    }

    /** Adds the completed passes {@code player} received and the shots he took to {@code tally}. */
    private static void count(List<RoundResult> rounds, String player, int[] tally) {
        for (RoundResult r : rounds) {
            for (MatchEvent e : r.events()) {
                if (e.type() == EventType.PASS && player.equals(e.targetId()) && Boolean.TRUE.equals(e.evidence().get("completed"))) tally[0]++;
                if (e.type() == EventType.SHOT && player.equals(e.actorId())) tally[1]++;
            }
        }
    }

}
