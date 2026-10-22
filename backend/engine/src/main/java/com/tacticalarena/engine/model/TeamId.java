package com.tacticalarena.engine.model;

public enum TeamId {
    BLUE, RED;

    public TeamId opponent() {
        return this == BLUE ? RED : BLUE;
    }
}
