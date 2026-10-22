package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;

/** TA-011: effort-proportional energy drain, reduced by the stamina attribute and never below zero. */
final class Stamina {
    private Stamina() {
    }

    static void drain(EngineBalanceConfig.Stamina s, Body b, double seconds, double meters) {
        double scale = s.staminaScaleBase() - s.staminaScaleSlope() * b.stamina() / 100.0;
        double perMeter = s.drainPerMeter() * (b.sprinting ? s.sprintFactor() : 1);
        double cost = (s.drainPerSecond() * seconds + perMeter * meters) * scale;
        if (b.keeper()) cost *= s.keeperDrainFactor();
        b.energy = Math.max(0, b.energy - cost);
    }
}
