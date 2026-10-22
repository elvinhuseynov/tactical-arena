package com.tacticalarena.engine.model;

import java.util.List;

public record KeeperAttributes(int shotStopping, int distribution, int handling) implements Attributes {
    @Override
    public List<Integer> values() {
        return List.of(shotStopping, distribution, handling);
    }
}
