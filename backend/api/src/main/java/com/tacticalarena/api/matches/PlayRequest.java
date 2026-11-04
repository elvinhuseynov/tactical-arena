package com.tacticalarena.api.matches;

import com.tacticalarena.engine.model.TeamTactics;

import java.util.List;

/**
 * Round-by-round play against a bot (D-078). The side whose controller is {@code MANUAL} is the human; {@code orders}
 * are that side's orders for rounds 1..k, oldest first. The server replays them to round k and returns only round k.
 */
public record PlayRequest(MatchSetup setup, List<RoundOrders> orders) {

    /**
     * @param substitutions made at the start of this round (D-094); null or empty for none
     * @param lineup        the eleven on the pitch in slot order after the substitutions, to move players between slots
     *                      (D-093); null keeps everyone where he is
     */
    public record RoundOrders(String formation, TeamTactics tactics, MatchSetup.TargetedInput targeted,
                              List<SubstitutionInput> substitutions, List<String> lineup) {
        public RoundOrders(String formation, TeamTactics tactics, MatchSetup.TargetedInput targeted) {
            this(formation, tactics, targeted, null, null);
        }
    }

    public record SubstitutionInput(String outId, String inId) {
    }
}
