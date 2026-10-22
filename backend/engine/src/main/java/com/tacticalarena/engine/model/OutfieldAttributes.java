package com.tacticalarena.engine.model;

import java.util.List;

public record OutfieldAttributes(int pace, int passing, int ballControl, int finishing, int defending, int stamina)
        implements Attributes {
    @Override
    public List<Integer> values() {
        return List.of(pace, passing, ballControl, finishing, defending, stamina);
    }
}
