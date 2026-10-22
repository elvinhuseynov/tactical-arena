package com.tacticalarena.lab;

import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.ManagerOrders;

import com.tacticalarena.engine.model.TeamId;

import java.util.function.BiFunction;

/**
 * Side A vs side B. Each paired seed is played twice: A as BLUE, then A as RED (squads and formations travel
 * with their side), so seed and side effects cancel within a pair.
 *
 * @param adjustment label of a change to A's starting orders ("" for none); {@code adjustA} receives A's side
 */
public record Matchup(String id, String policyA, Archetype squadA, FormationId formationA,
                      String policyB, Archetype squadB, FormationId formationB,
                      String adjustment, BiFunction<ManagerOrders, TeamId, ManagerOrders> adjustA) {

    public static Matchup of(String policyA, Archetype squadA, FormationId formationA,
                             String policyB, Archetype squadB, FormationId formationB) {
        return adjusted(policyA, squadA, formationA, policyB, squadB, formationB, "", (orders, side) -> orders);
    }

    public static Matchup adjusted(String policyA, Archetype squadA, FormationId formationA, String policyB,
                                   Archetype squadB, FormationId formationB, String adjustment,
                                   BiFunction<ManagerOrders, TeamId, ManagerOrders> adjustA) {
        String a = policyA + (adjustment.isEmpty() ? "" : "[" + adjustment + "]");
        String id = a + "/" + squadA + "/" + formationA.label() + " vs " + policyB + "/" + squadB + "/" + formationB.label();
        return new Matchup(id, policyA, squadA, formationA, policyB, squadB, formationB, adjustment, adjustA);
    }

    public boolean mirrored() {
        return policyA.equals(policyB) && squadA == squadB && formationA == formationB && adjustment.isEmpty();
    }
}
