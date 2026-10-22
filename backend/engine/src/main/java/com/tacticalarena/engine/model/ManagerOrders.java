package com.tacticalarena.engine.model;

/** SERVER-PRIVATE until full time. Do not add conditional plans until an engine rule exists. */
public record ManagerOrders(FormationId formation, TeamTactics tactics, TargetedOrder targetedOrder) {
    public static ManagerOrders defaults(FormationId formation) {
        return new ManagerOrders(formation, TeamTactics.defaults(), TargetedOrder.NONE);
    }

    public ManagerOrders withTactics(TeamTactics tactics) {
        return new ManagerOrders(formation, tactics, targetedOrder);
    }
}
