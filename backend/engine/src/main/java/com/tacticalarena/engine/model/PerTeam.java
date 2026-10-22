package com.tacticalarena.engine.model;

/** Ordered, immutable pair keyed by team; avoids hash-ordered maps inside the deterministic core. */
public record PerTeam<T>(T blue, T red) {
    public static <T> PerTeam<T> of(T blue, T red) {
        return new PerTeam<>(blue, red);
    }

    public T get(TeamId team) {
        return team == TeamId.BLUE ? blue : red;
    }

    public PerTeam<T> with(TeamId team, T value) {
        return team == TeamId.BLUE ? new PerTeam<>(value, red) : new PerTeam<>(blue, value);
    }
}
