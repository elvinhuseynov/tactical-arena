package com.tacticalarena.api.matches;

import com.tacticalarena.engine.model.TeamTactics;

import java.util.List;

/**
 * Round-by-round play against a bot (D-078). The side whose controller is {@code MANUAL} is the human; {@code orders}
 * are that side's orders for rounds 1..k, oldest first. The server replays them to round k and returns only round k.
 */
public record PlayRequest(MatchSetup setup, List<RoundOrders> orders) {

    public record RoundOrders(String formation, TeamTactics tactics, MatchSetup.TargetedInput targeted) {
    }
}
