package com.tacticalarena.api.matches;

import com.tacticalarena.api.matches.MatchSetup.SideSetup;
import com.tacticalarena.api.matches.MatchSetup.TargetedInput;
import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.policy.MatchRunner;
import com.tacticalarena.engine.policy.MatchRunner.PlayedMatch;
import com.tacticalarena.engine.policy.Policies;
import com.tacticalarena.engine.policy.Policy;
import com.tacticalarena.engine.policy.ScriptedPolicy;
import com.tacticalarena.engine.policy.StaticPolicy;
import com.tacticalarena.engine.tactics.OrderValidator;
import com.tacticalarena.engine.validation.PublicProjection;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/** Plays a whole match to full time from an untrusted setup. Stateless: the same setup always gives the same match. */
@Service
public class MatchService {
    public static final String MANUAL = "MANUAL";

    private final EngineBalanceConfig config = EngineBalanceConfig.defaults();

    public MatchReplay replay(MatchSetup setup) {
        MatchState start = startState(setup);
        PlayedMatch match = MatchRunner.play(start, policies(setup), config);
        List<MatchReplay.Round> rounds = new ArrayList<>();
        for (RoundResult r : match.rounds()) {
            rounds.add(new MatchReplay.Round(r.publicSummary(), r.events(), r.broadcast(), PublicProjection.of(r.nextState())));
        }
        return new MatchReplay(start.engineVersion(), config.version(), setup.seed(), PublicProjection.of(start), List.copyOf(rounds));
    }

    /** Re-plays the match (deterministic) and returns only the orders. Every call ends at full time. */
    public TacticalReveal reveal(MatchSetup setup) {
        PlayedMatch match = MatchRunner.play(startState(setup), policies(setup), config);
        return new TacticalReveal(match.finalState().score(),
                PerTeam.of(plans(match.ordersByRound().blue()), plans(match.ordersByRound().red())));
    }

    /** Round-by-round play (D-078): replays rounds 1..k from the human's orders and returns round k only. */
    public PlayRound playRound(PlayRequest request) {
        Scripted scripted = scripted(request);
        PlayedMatch match = MatchRunner.play(scripted.start(), scripted.policies(), config, request.orders().size());
        RoundResult last = match.rounds().get(match.rounds().size() - 1);
        return new PlayRound(scripted.start().engineVersion(), config.version(), request.setup().seed(),
                PublicProjection.of(scripted.start()), match.rounds().size() - 1,
                new MatchReplay.Round(last.publicSummary(), last.events(), last.broadcast(), PublicProjection.of(last.nextState())));
    }

    /** Both sides' orders for a round-by-round match; only once all ten rounds have been played. */
    public TacticalReveal playReveal(PlayRequest request) {
        if (request.orders() == null || request.orders().size() != MatchState.ROUNDS) {
            throw new IllegalArgumentException("The reveal is only available at full time (orders for all ten rounds)");
        }
        Scripted scripted = scripted(request);
        PlayedMatch match = MatchRunner.play(scripted.start(), scripted.policies(), config);
        return new TacticalReveal(match.finalState().score(),
                PerTeam.of(plans(match.ordersByRound().blue()), plans(match.ordersByRound().red())));
    }

    private record Scripted(MatchState start, PerTeam<Policy> policies) {
    }

    private static Scripted scripted(PlayRequest request) {
        if (request == null || request.setup() == null) throw new IllegalArgumentException("A match setup is required");
        MatchSetup setup = request.setup();
        if (setup.blue() == null || setup.red() == null) throw new IllegalArgumentException("Both sides are required");
        boolean blueHuman = MANUAL.equals(setup.blue().controller());
        boolean redHuman = MANUAL.equals(setup.red().controller());
        if (blueHuman == redHuman) throw new IllegalArgumentException("Exactly one side must be played by you (MANUAL)");
        List<PlayRequest.RoundOrders> input = request.orders();
        if (input == null || input.isEmpty() || input.size() > MatchState.ROUNDS) {
            throw new IllegalArgumentException("Orders for 1 to 10 rounds are required");
        }
        TeamId human = blueHuman ? TeamId.BLUE : TeamId.RED;
        MatchState fixture = startState(setup);
        List<ManagerOrders> orders = new ArrayList<>();
        for (PlayRequest.RoundOrders o : input) orders.add(validated(o, human, fixture));
        MatchState start = new MatchState(fixture.engineVersion(), fixture.balanceVersion(), 0, 0, fixture.score(), fixture.ball(),
                null, fixture.players(), fixture.activeOrders().with(human, orders.get(0)), fixture.firstHalfKickoff(),
                fixture.rngState());
        SideSetup bot = human == TeamId.BLUE ? setup.red() : setup.blue();
        Policy botPolicy = policy(bot);
        Policy you = new ScriptedPolicy(orders);
        return new Scripted(start, human == TeamId.BLUE ? PerTeam.of(you, botPolicy) : PerTeam.of(botPolicy, you));
    }

    /** One round's orders from an untrusted request, checked against the fixture they will be played in. */
    private static ManagerOrders validated(PlayRequest.RoundOrders o, TeamId team, MatchState fixture) {
        if (o == null || o.formation() == null) throw new IllegalArgumentException("Each round needs a formation");
        ManagerOrders m = new ManagerOrders(FormationId.fromLabel(o.formation()), o.tactics(), targeted(o.targeted()));
        OrderValidator.validate(m, team, fixture);
        return m;
    }

    /** The match as it stands before kick-off: both lineups placed, default orders. Validates the setup. */
    public MatchState kickoff(MatchSetup setup) {
        return startState(setup);
    }

    /** Throws if {@code orders} are not legal for {@code team} in this setup; nothing is played. */
    public void validate(MatchSetup setup, TeamId team, PlayRequest.RoundOrders orders) {
        validated(orders, team, startState(setup));
    }

    /**
     * Two managers, one per side (D-091): replays both sides' sealed orders for rounds 1..k (equal-length lists, oldest
     * first). Deterministic, like round-by-round play against a bot.
     */
    public PlayedMatch playBoth(MatchSetup setup, List<PlayRequest.RoundOrders> blue, List<PlayRequest.RoundOrders> red) {
        if (blue.isEmpty() || blue.size() != red.size() || blue.size() > MatchState.ROUNDS) {
            throw new IllegalArgumentException("Orders for 1 to 10 rounds are required");
        }
        MatchState fixture = startState(setup);
        List<ManagerOrders> b = new ArrayList<>();
        List<ManagerOrders> r = new ArrayList<>();
        for (int i = 0; i < blue.size(); i++) {
            b.add(validated(blue.get(i), TeamId.BLUE, fixture));
            r.add(validated(red.get(i), TeamId.RED, fixture));
        }
        MatchState start = new MatchState(fixture.engineVersion(), fixture.balanceVersion(), 0, 0, fixture.score(), fixture.ball(),
                null, fixture.players(), PerTeam.of(b.get(0), r.get(0)), fixture.firstHalfKickoff(), fixture.rngState());
        return MatchRunner.play(start, PerTeam.of(new ScriptedPolicy(b), new ScriptedPolicy(r)), config, b.size());
    }

    /** Both sides' plans and the final score of a finished two-manager match. */
    public TacticalReveal revealBoth(PlayedMatch match) {
        return new TacticalReveal(match.finalState().score(),
                PerTeam.of(plans(match.ordersByRound().blue()), plans(match.ordersByRound().red())));
    }

    private static List<TacticalReveal.RoundPlan> plans(List<ManagerOrders> orders) {
        List<TacticalReveal.RoundPlan> out = new ArrayList<>();
        for (int i = 0; i < orders.size(); i++) out.add(TacticalReveal.RoundPlan.of(i, orders.get(i)));
        return List.copyOf(out);
    }

    private static MatchState startState(MatchSetup setup) {
        if (setup == null || setup.blue() == null || setup.red() == null) throw new IllegalArgumentException("Both sides are required");
        SideSetup blue = setup.blue();
        SideSetup red = setup.red();
        if (blue.squad() == null || red.squad() == null) throw new IllegalArgumentException("Both squads are required");
        MatchState fixture = Squads.createFixture(new FixtureOptions(blue.squad(), red.squad(),
                formation(blue), formation(red), setup.seed(), blue.lineup(), red.lineup()));
        PerTeam<ManagerOrders> orders = PerTeam.of(orders(fixture, TeamId.BLUE, blue), orders(fixture, TeamId.RED, red));
        return new MatchState(fixture.engineVersion(), fixture.balanceVersion(), 0, 0, fixture.score(), fixture.ball(), null,
                fixture.players(), orders, fixture.firstHalfKickoff(), fixture.rngState());
    }

    private static FormationId formation(SideSetup side) {
        if (side.formation() == null) throw new IllegalArgumentException("Formation is required");
        return FormationId.fromLabel(side.formation());
    }

    private static ManagerOrders orders(MatchState fixture, TeamId team, SideSetup side) {
        TeamTactics tactics = side.tactics() == null ? TeamTactics.defaults() : side.tactics();
        ManagerOrders orders = new ManagerOrders(fixture.activeOrders().get(team).formation(), tactics, targeted(side.targeted()));
        OrderValidator.validate(orders, team, fixture);
        return orders;
    }

    private static TargetedOrder targeted(TargetedInput input) {
        if (input == null || input.kind() == null || input.kind() == TargetedInput.Kind.NONE) return TargetedOrder.NONE;
        return switch (input.kind()) {
            case MARK_PLAYER -> new TargetedOrder.MarkPlayer(input.playerId());
            case TARGET_DEFENDER -> new TargetedOrder.TargetDefender(input.playerId());
            case NONE -> TargetedOrder.NONE;
        };
    }

    private static PerTeam<Policy> policies(MatchSetup setup) {
        return PerTeam.of(policy(setup.blue()), policy(setup.red()));
    }

    private static Policy policy(SideSetup side) {
        String controller = side.controller() == null ? MANUAL : side.controller();
        if (MANUAL.equals(controller)) return new StaticPolicy(side.tactics() == null ? TeamTactics.defaults() : side.tactics());
        if (!Policies.NAMES.contains(controller)) {
            throw new IllegalArgumentException("Unknown controller " + controller + "; expected MANUAL or one of " + Policies.NAMES);
        }
        return Policies.create(controller, side.policySeed() == null ? 0 : side.policySeed());
    }
}
