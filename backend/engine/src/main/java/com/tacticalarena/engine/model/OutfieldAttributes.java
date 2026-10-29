package com.tacticalarena.engine.model;

import java.util.List;

/** @param heading winning and directing the ball in the air: aerial duels, crosses and headers (D-081) */
public record OutfieldAttributes(int pace, int passing, int ballControl, int finishing, int defending, int stamina,
                                 int heading) implements Attributes {
    @Override
    public List<Integer> values() {
        return List.of(pace, passing, ballControl, finishing, defending, stamina, heading);
    }
}
