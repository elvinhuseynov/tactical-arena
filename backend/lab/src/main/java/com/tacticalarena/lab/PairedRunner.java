package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.RoundSummary;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.policy.MatchRunner;
import com.tacticalarena.engine.policy.MatchRunner.PlayedMatch;
import com.tacticalarena.engine.policy.Policies;
import com.tacticalarena.engine.policy.Policy;

import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.IntStream;

/** Plays a matchup over paired, side-swapped seeds. Parallel across pairs; results keep pair order. */
public final class PairedRunner {
    private PairedRunner() {
    }

    public record Game<T>(GameRow row, T metrics) {
    }

    public static long fixtureSeed(long baseSeed, int pair) {
        return (baseSeed + pair) & 0xFFFFFFFFL;
    }

    /** Distinct per-side policy streams that stay attached to the side's policy across the swap. */
    public static long policySeed(long fixtureSeed, boolean sideA) {
        return (fixtureSeed * 0x9E3779B1L + (sideA ? 0x51ED27L : 0xA3C59AL)) & 0xFFFFFFFFL;
    }

    /**
     * @param extract computes extra per-game metrics while the full match is still in memory
     */
    public static <T> List<Game<T>> run(String suite, Matchup m, int pairs, long baseSeed, EngineBalanceConfig config,
                                        BiFunction<PlayedMatch, TeamId, T> extract) {
        return IntStream.range(0, pairs).parallel().boxed()
                .flatMap(pair -> List.of(TeamId.BLUE, TeamId.RED).stream()
                        .map(sideOfA -> play(suite, m, pair, fixtureSeed(baseSeed, pair), sideOfA, config, extract)))
                .toList();
    }

    public static <T> Game<T> play(String suite, Matchup m, int pair, long seed, TeamId sideOfA,
                                   EngineBalanceConfig config, BiFunction<PlayedMatch, TeamId, T> extract) {
        boolean aBlue = sideOfA == TeamId.BLUE;
        MatchState start = Squads.createFixture(new FixtureOptions(
                aBlue ? m.squadA() : m.squadB(), aBlue ? m.squadB() : m.squadA(),
                aBlue ? m.formationA() : m.formationB(), aBlue ? m.formationB() : m.formationA(), seed));
        start = new MatchState(start.engineVersion(), start.balanceVersion(), 0, 0, start.score(), start.ball(), null,
                start.players(), start.activeOrders().with(sideOfA, m.adjustA().apply(start.activeOrders().get(sideOfA), sideOfA)),
                start.firstHalfKickoff(), start.rngState());
        long seedA = policySeed(seed, true);
        long seedB = policySeed(seed, false);
        Policy a = Policies.create(m.policyA(), seedA);
        Policy b = Policies.create(m.policyB(), seedB);
        PlayedMatch match = MatchRunner.play(start, aBlue ? PerTeam.of(a, b) : PerTeam.of(b, a), config);
        GameRow row = toRow(suite, m, pair, seed, sideOfA, aBlue ? seedA : seedB, aBlue ? seedB : seedA, match, config);
        return new Game<>(row, extract.apply(match, sideOfA));
    }

    private static GameRow toRow(String suite, Matchup m, int pair, long seed, TeamId sideOfA, long seedBlue,
                                 long seedRed, PlayedMatch match, EngineBalanceConfig config) {
        boolean aBlue = sideOfA == TeamId.BLUE;
        int[] goals = {match.finalState().score().blue(), match.finalState().score().red()};
        int[] shots = new int[2];
        double[] cq = new double[2];
        int[] poss = new int[2];
        int[] passA = new int[2];
        int[] passC = new int[2];
        int[] lost = new int[2];
        int[] danger = new int[2];
        int[] offsides = new int[2];
        for (RoundResult r : match.rounds()) {
            RoundSummary s = r.publicSummary();
            for (TeamId t : TeamId.values()) {
                int i = t.ordinal();
                shots[i] += s.shots().get(t);
                cq[i] += s.chanceQuality().get(t);
                poss[i] += s.possessionSeconds().get(t);
                passA[i] += s.passesAttempted().get(t);
                passC[i] += s.passesCompleted().get(t);
                RoundSummary.BandCounts b = s.turnoversLostByBand().get(t);
                lost[i] += b.defensive() + b.buildup() + b.attacking() + b.finalThird();
                danger[i] += b.defensive();
            }
            for (MatchEvent e : r.events()) {
                if (e.type() == EventType.PASS && Boolean.TRUE.equals(e.evidence().get("offside"))) offsides[e.teamId().ordinal()]++;
            }
        }
        return new GameRow(suite, m.id(), pair, seed, sideOfA, aBlue ? m.policyA() : m.policyB(),
                aBlue ? m.policyB() : m.policyA(), seedBlue, seedRed,
                (aBlue ? m.squadA() : m.squadB()).name(), (aBlue ? m.squadB() : m.squadA()).name(),
                (aBlue ? m.formationA() : m.formationB()).label(), (aBlue ? m.formationB() : m.formationA()).label(),
                goals, shots, cq, poss, passA, passC, lost, danger, offsides,
                match.finalState().engineVersion(), config.hash());
    }
}
