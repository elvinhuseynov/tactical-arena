package com.tacticalarena.engine.sim;

/**
 * A feasible possession action. {@code success} is the execution probability used both as the decision maker's
 * risk estimate and for resolution; {@code utility} drives the softmax choice. For a lofted pass into a covered
 * receiver, {@code aerialWin} is the receiver's chance of winning the header and is already folded into success.
 */
record Option(
        Kind kind,
        Body receiver,
        double toX,
        double toY,
        double lengthM,
        double laneOpenness,
        double receiverPressure,
        double nearestDefenderM,
        double chanceQuality,
        double success,
        double utility,
        double aerialWin) {

    /** An action without an aerial contest (aerialWin = 1). */
    Option(Kind kind, Body receiver, double toX, double toY, double lengthM, double laneOpenness,
           double receiverPressure, double nearestDefenderM, double chanceQuality, double success, double utility) {
        this(kind, receiver, toX, toY, lengthM, laneOpenness, receiverPressure, nearestDefenderM, chanceQuality, success,
                utility, 1);
    }

    enum Kind {
        PASS_SHORT, PASS_PROGRESSIVE, PASS_LONG, PASS_SWITCH, CUT_BACK, THROUGH_BALL, CARRY_ADVANCE, CARRY_RETAIN, SHOT,
        CLEARANCE, CLEAR_TO_TOUCH, CROSS;

        boolean isPass() {
            return ordinal() <= THROUGH_BALL.ordinal();
        }

        String passType() {
            return switch (this) {
                case PASS_SHORT -> "SHORT";
                case PASS_PROGRESSIVE -> "PROGRESSIVE";
                case PASS_LONG -> "LONG";
                case PASS_SWITCH -> "SWITCH";
                case CUT_BACK -> "CUTBACK";
                case THROUGH_BALL -> "THROUGH";
                case CLEARANCE -> "CLEARANCE";
                case CLEAR_TO_TOUCH -> "TOUCH";
                case CROSS -> "CROSS";
                default -> throw new IllegalStateException(name() + " is not a pass");
            };
        }
    }

    String label() {
        return receiver == null ? kind.name() : kind.name() + "->" + receiver.id();
    }
}
