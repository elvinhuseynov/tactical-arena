package com.tacticalarena.engine.sim;

/**
 * A feasible possession action. {@code success} is the execution probability used both as the decision maker's
 * risk estimate and for resolution; {@code utility} drives the softmax choice.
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
        double utility) {

    enum Kind {
        PASS_SHORT, PASS_PROGRESSIVE, PASS_LONG, PASS_SWITCH, THROUGH_BALL, CARRY_ADVANCE, CARRY_RETAIN, SHOT, CLEARANCE,
        CLEAR_TO_TOUCH, CROSS;

        boolean isPass() {
            return ordinal() <= THROUGH_BALL.ordinal();
        }

        String passType() {
            return switch (this) {
                case PASS_SHORT -> "SHORT";
                case PASS_PROGRESSIVE -> "PROGRESSIVE";
                case PASS_LONG -> "LONG";
                case PASS_SWITCH -> "SWITCH";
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
