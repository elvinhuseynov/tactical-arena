package com.tacticalarena.engine.model;

public sealed interface TargetedOrder {
    record None() implements TargetedOrder {
    }

    record MarkPlayer(String targetOpponentPlayerId) implements TargetedOrder {
    }

    record TargetDefender(String targetOpponentPlayerId) implements TargetedOrder {
    }

    TargetedOrder NONE = new None();
}
