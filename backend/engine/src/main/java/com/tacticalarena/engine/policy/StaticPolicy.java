package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.TeamTactics;

/** Plays one fixed tactical plan all match (keeps its formation and targeted order). Used for payoff matrices. */
public final class StaticPolicy implements Policy {
    private final TeamTactics tactics;

    public StaticPolicy(TeamTactics tactics) {
        this.tactics = tactics;
    }

    /** {@code buildUp,posture,focus,width,regain}, e.g. {@code DIRECT,HIGH,BALANCED,BALANCED,COUNTER}. */
    public static StaticPolicy parse(String csv) {
        String[] v = csv.split(",");
        if (v.length != 5) throw new IllegalArgumentException("Static plan needs 5 values: " + csv);
        return new StaticPolicy(new TeamTactics(TeamTactics.BuildUp.valueOf(v[0]), TeamTactics.DefensivePosture.valueOf(v[1]),
                TeamTactics.AttackFocus.valueOf(v[2]), TeamTactics.DefensiveWidth.valueOf(v[3]), TeamTactics.AfterRegain.valueOf(v[4])));
    }

    @Override
    public String name() {
        return "STATIC";
    }

    @Override
    public ManagerOrders decide(PolicyContext context) {
        return context.ownOrders().withTactics(tactics);
    }
}
