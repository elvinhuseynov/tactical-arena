package com.tacticalarena.engine.cli;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.PrivateAudit;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.RoundSummary;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.policy.MatchRunner;
import com.tacticalarena.engine.policy.Policies;
import com.tacticalarena.engine.policy.Policy;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Headless AI-vs-AI match. Sides default to the PASSIVE policy; {@code --blue-policy}/{@code --red-policy} pick any
 * policy (PASSIVE, RANDOM, REACTIVE, COUNTER, STATIC:...) so any batch row can be replayed as a full trace from its
 * fixture seed, policy seeds and config.
 *
 * <pre>
 * ./gradlew :engine:run --args="--seed 42 --blue-tactics DIRECT,HIGH,LEFT,NARROW,COUNTER --trace 15"
 * ./gradlew :engine:run --args="--seed 7 --blue-policy COUNTER --red-policy RANDOM --red-policy-seed 123"
 * </pre>
 */
public final class HeadlessMatch {
    private HeadlessMatch() {
    }

    public static void main(String[] args) {
        Map<String, String> a = parse(args);
        long seed = Long.parseLong(a.getOrDefault("seed", "42"));
        int trace = Integer.parseInt(a.getOrDefault("trace", "12"));
        FixtureOptions options = new FixtureOptions(
                Archetype.valueOf(a.getOrDefault("blue-squad", "POSSESSION")),
                Archetype.valueOf(a.getOrDefault("red-squad", "COUNTER")),
                FormationId.fromLabel(a.getOrDefault("blue-formation", "4-3-3")),
                FormationId.fromLabel(a.getOrDefault("red-formation", "4-4-2")), seed);
        EngineBalanceConfig config = EngineBalanceConfig.defaults();
        MatchState state = Squads.createFixture(options);
        PerTeam<ManagerOrders> start = state.activeOrders();
        if (a.containsKey("blue-tactics")) start = start.with(TeamId.BLUE, start.blue().withTactics(tactics(a.get("blue-tactics"))));
        if (a.containsKey("red-tactics")) start = start.with(TeamId.RED, start.red().withTactics(tactics(a.get("red-tactics"))));
        state = new MatchState(state.engineVersion(), state.balanceVersion(), 0, 0, state.score(), state.ball(), null,
                state.players(), start, state.firstHalfKickoff(), state.rngState());
        String bluePolicy = a.getOrDefault("blue-policy", "PASSIVE");
        String redPolicy = a.getOrDefault("red-policy", "PASSIVE");
        PerTeam<Policy> policies = PerTeam.of(
                Policies.create(bluePolicy, Long.parseLong(a.getOrDefault("blue-policy-seed", "0"))),
                Policies.create(redPolicy, Long.parseLong(a.getOrDefault("red-policy-seed", "0"))));

        System.out.printf("Tactical Arena — headless match | engine %s | %s | config %s%n",
                state.engineVersion(), config.version(), config.hash().substring(0, 12));
        System.out.printf("seed %d | BLUE %s %s (%s) vs RED %s %s (%s)%n%n", seed, options.blueSquad(),
                options.blueFormation().label(), bluePolicy, options.redSquad(), options.redFormation().label(), redPolicy);

        MatchRunner.PlayedMatch match = MatchRunner.play(state, policies, config);
        List<RoundResult> rounds = match.rounds();
        for (RoundResult result : rounds) {
            printRound(result);
            if (result.nextState().simulatedSecond() == MatchState.HALF_TIME_SECONDS) System.out.println("  --- HALF TIME ---");
        }
        state = match.finalState();
        System.out.printf("%nFULL TIME  BLUE %d : %d RED%n", state.score().blue(), state.score().red());
        System.out.println("\nTactical reveal (allowed after full time): buildUp/posture/focus/width/regain, formation, targeted order");
        for (TeamId team : TeamId.values()) {
            List<ManagerOrders> timeline = match.ordersByRound().get(team);
            for (int r = 0; r < timeline.size(); r++) {
                ManagerOrders o = timeline.get(r);
                TeamTactics t = o.tactics();
                System.out.printf("  %-4s R%-2d %s/%s/%s/%s/%s %s %s%n", team, r + 1, t.buildUp(), t.defensivePosture(),
                        t.attackFocus(), t.defensiveWidth(), t.afterRegain(), o.formation().label(), o.targetedOrder());
            }
        }
        printTrace(rounds.get(0), trace);
    }

    private static void printRound(RoundResult r) {
        RoundSummary s = r.publicSummary();
        int total = Math.max(1, s.possessionSeconds().blue() + s.possessionSeconds().red());
        System.out.printf("Round %2d (%2d'-%2d')  score %d:%d  shots %d:%d  on target %d:%d  chance quality %.2f:%.2f"
                        + "  possession %d%%  passes %d/%d : %d/%d  corners %d:%d  fouls %d:%d%n",
                s.roundIndex() + 1, s.fromSecond() / 60, s.toSecond() / 60,
                r.nextState().score().blue(), r.nextState().score().red(), s.shots().blue(), s.shots().red(),
                s.shotsOnTarget().blue(), s.shotsOnTarget().red(), s.chanceQuality().blue(), s.chanceQuality().red(),
                100 * s.possessionSeconds().blue() / total, s.passesCompleted().blue(), s.passesAttempted().blue(),
                s.passesCompleted().red(), s.passesAttempted().red(), s.corners().blue(), s.corners().red(),
                s.foulsCommitted().blue(), s.foulsCommitted().red());
        for (RoundSummary.KeyEvent k : s.keyEvents()) {
            if (k.type().name().equals("GOAL") || k.type().name().equals("SAVE")) {
                System.out.printf("    %s %5s %-5s %-22s %s%n", minute(k.second()), k.type(), k.teamId(), k.actorId(),
                        String.join(" ", k.explanations()));
            }
        }
    }

    private static void printTrace(RoundResult r, int count) {
        if (count <= 0) return;
        System.out.printf("%nEvent trace, round 1 (first %d events) with the private decision behind each action:%n", count);
        Map<String, PrivateAudit.DecisionTrace> decisions = new HashMap<>();
        for (PrivateAudit.DecisionTrace d : r.privateAudit().decisions()) decisions.put(d.eventId(), d);
        for (MatchEvent e : r.events().subList(0, Math.min(count, r.events().size()))) {
            System.out.printf("  %s #%-3d %-12s %-4s %-20s -> %-20s %s %s%n", minute(e.second()), e.sequence(), e.type(),
                    e.teamId(), e.actorId(), e.targetId() == null ? "" : e.targetId(), e.evidence(), e.reasonCodes());
            PrivateAudit.DecisionTrace d = decisions.get(e.id());
            if (d != null) {
                PrivateAudit.OptionScore chosen = d.options().get(d.chosenIndex());
                System.out.printf("        decision: chose %s (p=%.2f of %d options), success p=%.2f, roll %.3f%n",
                        chosen.label(), chosen.choiceProbability(), d.options().size(), d.executionProbability(), d.roll());
            }
        }
    }

    private static String minute(int second) {
        return String.format("%2d:%02d", second / 60, second % 60);
    }

    private static TeamTactics tactics(String csv) {
        String[] v = csv.split(",");
        if (v.length != 5) throw new IllegalArgumentException("Tactics need 5 values: buildUp,posture,focus,width,regain");
        return new TeamTactics(TeamTactics.BuildUp.valueOf(v[0]), TeamTactics.DefensivePosture.valueOf(v[1]),
                TeamTactics.AttackFocus.valueOf(v[2]), TeamTactics.DefensiveWidth.valueOf(v[3]),
                TeamTactics.AfterRegain.valueOf(v[4]));
    }

    private static Map<String, String> parse(String[] args) {
        Map<String, String> out = new HashMap<>();
        for (int i = 0; i + 1 < args.length; i += 2) {
            if (!args[i].startsWith("--")) throw new IllegalArgumentException("Unexpected argument " + args[i]);
            out.put(args[i].substring(2), args[i + 1]);
        }
        return out;
    }
}
