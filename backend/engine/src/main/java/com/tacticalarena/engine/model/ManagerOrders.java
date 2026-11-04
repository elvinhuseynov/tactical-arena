package com.tacticalarena.engine.model;

import java.util.List;

/**
 * SERVER-PRIVATE until full time. Do not add conditional plans until an engine rule exists.
 *
 * @param substitutions made at the start of the round these orders are submitted for (D-094); empty once applied
 * @param lineup        the eleven on the pitch in slot order after the substitutions, keeper first, to move players
 *                      between slots (D-093); null keeps everyone in his slot. Cleared once applied.
 */
public record ManagerOrders(FormationId formation, TeamTactics tactics, TargetedOrder targetedOrder,
                            List<Substitution> substitutions, List<String> lineup) {
    public ManagerOrders {
        substitutions = substitutions == null ? List.of() : List.copyOf(substitutions);
        lineup = lineup == null ? null : List.copyOf(lineup);
    }

    public ManagerOrders(FormationId formation, TeamTactics tactics, TargetedOrder targetedOrder) {
        this(formation, tactics, targetedOrder, List.of(), null);
    }

    public static ManagerOrders defaults(FormationId formation) {
        return new ManagerOrders(formation, TeamTactics.defaults(), TargetedOrder.NONE);
    }

    public ManagerOrders withTactics(TeamTactics tactics) {
        return new ManagerOrders(formation, tactics, targetedOrder, substitutions, lineup);
    }

    public ManagerOrders withTargetedOrder(TargetedOrder targeted) {
        return new ManagerOrders(formation, tactics, targeted, substitutions, lineup);
    }

    /** The standing plan once this round's substitutions and moves are made. */
    public ManagerOrders standing() {
        return substitutions.isEmpty() && lineup == null ? this : new ManagerOrders(formation, tactics, targetedOrder);
    }
}
