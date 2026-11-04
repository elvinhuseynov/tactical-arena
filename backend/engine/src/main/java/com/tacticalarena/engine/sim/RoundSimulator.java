package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.RoundResult;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.tactics.OrderValidator;
import com.tacticalarena.engine.validation.MatchStateValidator;

import java.util.Map;

/** Public engine entry point (03_ENGINE_SPEC §3). Pure: no clock, IO or global randomness. */
public final class RoundSimulator {
    private RoundSimulator() {
    }

    /**
     * Simulates exactly one nine-minute round.
     *
     * @param orders new orders per team; a team that is absent keeps its currently active plan
     * @throws IllegalStateException    if the state is invalid, the match is complete, or the config version differs
     * @throws IllegalArgumentException if submitted orders are invalid
     */
    public static RoundResult simulateRound(MatchState state, Map<TeamId, ManagerOrders> orders,
                                            EngineBalanceConfig config) {
        MatchStateValidator.validate(state);
        if (state.roundIndex() >= MatchState.ROUNDS) throw new IllegalStateException("Match already complete");
        if (!config.version().equals(state.balanceVersion())) {
            throw new IllegalStateException("Config " + config.version() + " does not match match balance "
                    + state.balanceVersion());
        }
        PerTeam<ManagerOrders> active = state.activeOrders();
        for (TeamId team : TeamId.values()) {
            ManagerOrders submitted = orders.get(team);
            if (submitted != null) {
                OrderValidator.validate(submitted, team, state, config.substitutions());
                active = active.with(team, submitted);
            }
        }
        Changes.Applied changed = Changes.apply(state, active);
        Sim sim = new Sim(changed.state(), changed.orders(), config);
        sim.substitutions = changed.made();
        sim.run();
        MatchState next = sim.nextState();
        MatchStateValidator.validate(next);
        return new RoundResult(next, sim.events(), sim.summary(), sim.audit(), sim.replay(), sim.broadcast());
    }
}
