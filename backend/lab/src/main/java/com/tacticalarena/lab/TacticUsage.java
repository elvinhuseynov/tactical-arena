package com.tacticalarena.lab;

import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.policy.MatchRunner.PlayedMatch;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Strategy distribution: how many rounds each setting was in force, per policy. */
public final class TacticUsage {
    private TacticUsage() {
    }

    public record SideUsage(Map<String, Integer> sideA, Map<String, Integer> sideB) {
    }

    public static SideUsage of(PlayedMatch match, TeamId sideOfA) {
        return new SideUsage(count(match.ordersByRound().get(sideOfA)), count(match.ordersByRound().get(sideOfA.opponent())));
    }

    private static Map<String, Integer> count(List<ManagerOrders> rounds) {
        Map<String, Integer> c = new TreeMap<>();
        for (ManagerOrders o : rounds) {
            TeamTactics t = o.tactics();
            c.merge("formation=" + o.formation().label(), 1, Integer::sum);
            c.merge("buildUp=" + t.buildUp(), 1, Integer::sum);
            c.merge("defensivePosture=" + t.defensivePosture(), 1, Integer::sum);
            c.merge("attackFocus=" + t.attackFocus(), 1, Integer::sum);
            c.merge("defensiveWidth=" + t.defensiveWidth(), 1, Integer::sum);
            c.merge("afterRegain=" + t.afterRegain(), 1, Integer::sum);
            String targeted = o.targetedOrder() instanceof TargetedOrder.MarkPlayer ? "MARK_PLAYER"
                    : o.targetedOrder() instanceof TargetedOrder.TargetDefender ? "TARGET_DEFENDER" : "NONE";
            c.merge("targetedOrder=" + targeted, 1, Integer::sum);
        }
        return c;
    }

    public static void add(Map<String, Map<String, Integer>> byPolicy, String policy, Map<String, Integer> counts) {
        Map<String, Integer> target = byPolicy.computeIfAbsent(policy, k -> new TreeMap<>());
        counts.forEach((k, v) -> target.merge(k, v, Integer::sum));
    }
}
