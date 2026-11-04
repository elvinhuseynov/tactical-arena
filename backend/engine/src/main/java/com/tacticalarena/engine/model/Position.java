package com.tacticalarena.engine.model;

/** WB: a wing-back, a defender who plays higher and wider than a full-back (D-092). */
public enum Position {
    GK, CB, FB, WB, DM, CM, AM, W, ST;

    public boolean isDefender() {
        return this == CB || this == FB || this == WB;
    }

    public boolean isRunner() {
        return this == W || this == ST || this == AM;
    }
}
