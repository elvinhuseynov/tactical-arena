package com.tacticalarena.engine.model;

public enum Position {
    GK, CB, FB, DM, CM, AM, W, ST;

    public boolean isDefender() {
        return this == CB || this == FB;
    }

    public boolean isRunner() {
        return this == W || this == ST || this == AM;
    }
}
