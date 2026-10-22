package com.tacticalarena.engine.model;

import java.util.List;

/** Ratings 1–100 express ability; they are never used directly as success percentages (D-012). */
public sealed interface Attributes permits OutfieldAttributes, KeeperAttributes {
    List<Integer> values();
}
