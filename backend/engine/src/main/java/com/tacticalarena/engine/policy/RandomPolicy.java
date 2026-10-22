package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.PublicMatchView.PublicPlayer;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.rng.Rng;

import java.util.List;

/** Picks a uniformly random legal plan every round, from its own seeded stream (never the match RNG). */
public final class RandomPolicy implements Policy {
    private final Rng rng;

    public RandomPolicy(long seed) {
        this.rng = new Rng(seed);
    }

    @Override
    public String name() {
        return "RANDOM";
    }

    private <T> T pick(T[] values) {
        return values[(int) (rng.next() * values.length)];
    }

    private <T> T pick(List<T> values) {
        return values.get((int) (rng.next() * values.size()));
    }

    @Override
    public ManagerOrders decide(PolicyContext context) {
        TeamTactics tactics = new TeamTactics(pick(TeamTactics.BuildUp.values()),
                pick(TeamTactics.DefensivePosture.values()), pick(TeamTactics.AttackFocus.values()),
                pick(TeamTactics.DefensiveWidth.values()), pick(TeamTactics.AfterRegain.values()));
        List<PublicPlayer> opponents = context.view().players().stream()
                .filter(p -> p.teamId() == context.opponent()).toList();
        double r = rng.next();
        TargetedOrder targeted;
        if (r < 0.5) {
            targeted = TargetedOrder.NONE;
        } else if (r < 0.75) {
            targeted = new TargetedOrder.MarkPlayer(pick(opponents.stream().filter(p -> !p.goalkeeper()).toList()).id());
        } else {
            targeted = new TargetedOrder.TargetDefender(pick(opponents.stream()
                    .filter(p -> p.position() == Position.CB || p.position() == Position.FB).toList()).id());
        }
        return new ManagerOrders(pick(FormationId.values()), tactics, targeted);
    }
}
