package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.model.ManagerOrders;

import java.util.List;

/**
 * A human manager's orders, round by round (D-078). Replaying the same orders reproduces the same match, because
 * the opposing policy only ever sees public history; the server can therefore stay stateless.
 */
public final class ScriptedPolicy implements Policy {
    private final List<ManagerOrders> orders;

    /** @param orders the orders for rounds 1..k; later rounds keep the last ones */
    public ScriptedPolicy(List<ManagerOrders> orders) {
        if (orders.isEmpty()) throw new IllegalArgumentException("At least one round of orders is required");
        this.orders = List.copyOf(orders);
    }

    @Override
    public String name() {
        return "SCRIPTED";
    }

    @Override
    public ManagerOrders decide(PolicyContext context) {
        return orders.get(Math.min(context.view().roundIndex(), orders.size() - 1));
    }
}
