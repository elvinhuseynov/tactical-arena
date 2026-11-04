package com.tacticalarena.api.matches;

import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamTactics;

import java.util.List;

/** The orders each side played in every round. Only ever served for a match that has reached full time. */
public record TacticalReveal(PerTeam<Integer> finalScore, PerTeam<List<RoundPlan>> plans) {

    /**
     * @param substitutions made at the start of the round (D-094)
     * @param lineup        the eleven in slot order when the side moved players between slots that round (D-093); else null
     */
    public record RoundPlan(int roundIndex, String formation, TeamTactics tactics, MatchSetup.TargetedInput targeted,
                            List<PlayRequest.SubstitutionInput> substitutions, List<String> lineup) {
        static RoundPlan of(int roundIndex, ManagerOrders orders) {
            MatchSetup.TargetedInput targeted;
            if (orders.targetedOrder() instanceof TargetedOrder.MarkPlayer mark) {
                targeted = new MatchSetup.TargetedInput(MatchSetup.TargetedInput.Kind.MARK_PLAYER, mark.targetOpponentPlayerId());
            } else if (orders.targetedOrder() instanceof TargetedOrder.TargetDefender target) {
                targeted = new MatchSetup.TargetedInput(MatchSetup.TargetedInput.Kind.TARGET_DEFENDER, target.targetOpponentPlayerId());
            } else {
                targeted = new MatchSetup.TargetedInput(MatchSetup.TargetedInput.Kind.NONE, null);
            }
            return new RoundPlan(roundIndex, orders.formation().label(), orders.tactics(), targeted,
                    orders.substitutions().stream().map(x -> new PlayRequest.SubstitutionInput(x.outId(), x.inId())).toList(),
                    orders.lineup());
        }
    }
}
