package com.tacticalarena.engine.model;

/** One change in a side's orders (D-094): {@code outId} leaves the pitch for good and {@code inId} takes his slot. */
public record Substitution(String outId, String inId) {
}
