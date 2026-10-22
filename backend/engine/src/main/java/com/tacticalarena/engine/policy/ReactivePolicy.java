package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.RoundSummary;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.model.TeamTactics.AfterRegain;
import com.tacticalarena.engine.model.TeamTactics.BuildUp;
import com.tacticalarena.engine.model.TeamTactics.DefensivePosture;
import com.tacticalarena.engine.model.TeamTactics.DefensiveWidth;

/**
 * Reacts to its own results and the scoreline, like a cautious human manager. It does not model the
 * opponent's style; that is {@link ObservationalCounterPolicy}.
 */
public final class ReactivePolicy implements Policy {
    @Override
    public String name() {
        return "REACTIVE";
    }

    @Override
    public ManagerOrders decide(PolicyContext context) {
        if (context.history().isEmpty()) return context.ownOrders();
        TeamTactics t = context.ownOrders().tactics();
        RoundSummary last = context.history().get(context.history().size() - 1).summary();
        int goalDiff = context.view().score().get(context.team()) - context.view().score().get(context.opponent());
        int roundsPlayed = context.view().roundIndex();
        int shotsAgainst = last.shots().get(context.opponent());
        double chancesAgainst = last.chanceQuality().get(context.opponent());
        int shotsFor = last.shots().get(context.team());

        TeamTactics next;
        if (roundsPlayed >= 6 && goalDiff < 0) {
            next = new TeamTactics(BuildUp.DIRECT, DefensivePosture.HIGH, t.attackFocus(), DefensiveWidth.BALANCED, AfterRegain.COUNTER);
        } else if (roundsPlayed >= 6 && goalDiff > 0) {
            next = new TeamTactics(BuildUp.MIXED, DefensivePosture.LOW, t.attackFocus(), DefensiveWidth.NARROW, AfterRegain.SECURE);
        } else if (shotsAgainst >= 3 || chancesAgainst > 0.25) {
            next = new TeamTactics(t.buildUp(), DefensivePosture.LOW, t.attackFocus(), DefensiveWidth.NARROW, AfterRegain.SECURE);
        } else if (shotsFor <= 1) {
            next = new TeamTactics(BuildUp.DIRECT, DefensivePosture.HIGH, t.attackFocus(), t.defensiveWidth(), AfterRegain.COUNTER);
        } else {
            next = t;
        }
        return context.ownOrders().withTactics(next);
    }
}
