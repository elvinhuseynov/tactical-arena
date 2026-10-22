package com.tacticalarena.engine.policy;

import java.util.List;

public final class Policies {
    public static final List<String> NAMES = List.of("PASSIVE", "RANDOM", "REACTIVE", "COUNTER");

    private Policies() {
    }

    /**
     * Fresh, deterministic instance for one match; {@code seed} only matters for RANDOM.
     * {@code STATIC:buildUp,posture,focus,width,regain} plays one fixed plan.
     */
    public static Policy create(String name, long seed) {
        if (name.startsWith("STATIC:")) return StaticPolicy.parse(name.substring("STATIC:".length()));
        return switch (name) {
            case "PASSIVE" -> new PassivePolicy();
            case "RANDOM" -> new RandomPolicy(seed);
            case "REACTIVE" -> new ReactivePolicy();
            case "COUNTER" -> new ObservationalCounterPolicy();
            default -> throw new IllegalArgumentException("Unknown policy " + name + "; expected one of " + NAMES);
        };
    }
}
