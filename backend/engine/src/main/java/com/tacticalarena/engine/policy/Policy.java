package com.tacticalarena.engine.policy;

import com.tacticalarena.engine.model.ManagerOrders;

/**
 * A bot manager. It has the same command permissions as a human (any legal {@link ManagerOrders}) and the same
 * information ({@link PolicyContext}). Implementations must be deterministic given their construction seed.
 */
public interface Policy {
    String name();

    ManagerOrders decide(PolicyContext context);
}
