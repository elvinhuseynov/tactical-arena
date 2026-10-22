package com.tacticalarena.engine.model;

/** One of the 20 logical zones, in the owning team's perspective (see {@link com.tacticalarena.engine.pitch.Pitch}). */
public record Zone(Lane lane, Band band) {
    public String id() {
        return band + ":" + lane;
    }
}
