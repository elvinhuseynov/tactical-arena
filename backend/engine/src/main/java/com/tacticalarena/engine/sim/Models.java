package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.pitch.Pitch;

/**
 * Execution-probability models. Each one combines footballer ability with the concrete situation
 * (distance, pressure, lane, fatigue). None of them reads a tactic.
 */
final class Models {
    private Models() {
    }

    static double sigmoid(double z) {
        return 1 / (1 + StrictMath.exp(-z));
    }

    static double logit(double p) {
        double q = Math.max(1e-9, Math.min(1 - 1e-9, p));
        return StrictMath.log(q / (1 - q));
    }

    /** Rating centred at 60 and scaled per 20 points, after fatigue. */
    static double skill(double rating, double fitness) {
        return (rating * fitness - 60) / 20.0;
    }

    /** @param localEdge D-085 local numbers around the receiver, as a logit shift (0 when even) */
    static double pass(EngineBalanceConfig.Passing p, Body passer, Body receiver, double lengthM,
                       double passerPressure, double laneOpenness, double receiverPressure, double localEdge) {
        return sigmoid(p.bias() + localEdge
                + p.skill() * skill(passer.passing(), passer.fitness())
                - p.pressure() * passerPressure
                - p.lengthPer10m() * lengthM / 10
                - p.laneBlocked() * (1 - laneOpenness)
                + p.receiverControl() * skill(receiver.ballControl(), receiver.fitness())
                - p.receiverPressure() * Math.max(0, receiverPressure - p.receiverPressureFree()));
    }

    /** @param raceMarginM how many meters ahead of the nearest defender the runner arrives (negative = behind) */
    static double throughBall(EngineBalanceConfig.Passing p, Body passer, Body receiver, double lengthM,
                              double passerPressure, double laneOpenness, double raceMarginM, double localEdge) {
        return sigmoid(p.bias() + localEdge
                + p.skill() * skill(passer.passing(), passer.fitness())
                - p.pressure() * passerPressure
                - p.lengthPer10m() * lengthM / 10
                - p.laneBlocked() * (1 - laneOpenness)
                + p.receiverControl() * skill(receiver.ballControl(), receiver.fitness())
                + p.throughRace() * raceMarginM);
    }

    static double carry(EngineBalanceConfig.Carrying c, Body carrier, double pressure, int nearestDefenderPace,
                        boolean advance, double localEdge) {
        double base = (advance ? c.bias() : c.bias() + 1.0) + localEdge;
        double press = advance ? pressure : pressure * 0.6;
        return sigmoid(base
                + c.control() * skill(carrier.ballControl(), carrier.fitness())
                + c.paceEdge() * (carrier.pace() * carrier.fitness() - nearestDefenderPace) / 20.0
                - c.pressure() * press);
    }

    /**
     * Prototype chance quality: an uncalibrated scoring estimate, NOT xG (README). Zero when no shot is plausible.
     *
     * @param relX shooter position in the attacking team's frame
     */
    static double chanceQuality(EngineBalanceConfig.Shooting s, double relX, double relY, double pressure,
                                int blockers, int finishing, double fitness, int keeperShotStopping) {
        double distance = distanceToGoalM(relX, relY);
        if (relX < s.minRelX() || distance > s.maxMeters()) return 0;
        double lateral = Math.abs(relY - 5000) * Pitch.WIDTH_M / Pitch.SIZE;
        return sigmoid(s.bias()
                - s.distancePerM() * distance
                - s.lateralPer10m() * lateral / 10
                - s.pressure() * pressure
                - s.blockerPenalty() * blockers
                + s.finishing() * skill(finishing, fitness)
                - s.keeper() * (keeperShotStopping - 75) / 10.0);
    }

    static double distanceToGoalM(double relX, double relY) {
        return Pitch.meters(relX, relY, Pitch.SIZE, 5000);
    }

    static double keeperHolds(EngineBalanceConfig.Shooting s, int handling) {
        return sigmoid(s.holdBias() + s.holdHandling() * (handling - 75) / 10.0);
    }
}
