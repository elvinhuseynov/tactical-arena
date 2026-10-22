package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.model.ManagerOrders;

/** Keeps its starting plan for the whole match. */
public final class PassivePolicy implements Policy {
    @Override
    public String name() {
        return "PASSIVE";
    }

    @Override
    public ManagerOrders decide(PolicyContext context) {
        return context.ownOrders();
    }
}
