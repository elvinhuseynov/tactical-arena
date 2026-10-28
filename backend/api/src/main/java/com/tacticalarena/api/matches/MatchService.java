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
                formation(blue), formation(red), setup.seed()));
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
