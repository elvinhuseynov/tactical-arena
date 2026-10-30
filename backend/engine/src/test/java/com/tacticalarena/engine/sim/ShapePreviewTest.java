package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.TeamTactics;
import com.tacticalarena.engine.sim.ShapePreview.Scenario;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** D-090: the planning preview shows the engine's own positioning for one side's orders. */
class ShapePreviewTest {
    private static final TeamTactics DEFAULTS = TeamTactics.defaults();

    private static ShapePreview.Result preview(TeamTactics t, Scenario s) {
        return ShapePreview.preview(Archetype.BALANCED, FormationId.F_4_3_3, t, s, Matches.CONFIG);
    }

    private static double blueOutfieldMeanX(ShapePreview.Result r) {
        return r.players().stream().filter(p -> p.playerId().startsWith("BLUE") && !p.playerId().endsWith("-1"))
                .mapToInt(ShapePreview.Target::x).average().orElseThrow();
    }

    @Test
    void isDeterministic() {
        for (Scenario s : Scenario.values()) assertEquals(preview(DEFAULTS, s), preview(DEFAULTS, s));
    }

    @Test
    void afterRegainOrdersOnlyShowWhenTheBallHasJustBeenWon() {
        TeamTactics counter = Matches.regain(DEFAULTS, TeamTactics.AfterRegain.COUNTER);
        TeamTactics secure = Matches.regain(DEFAULTS, TeamTactics.AfterRegain.SECURE);
        assertEquals(preview(counter, Scenario.BUILD_UP), preview(secure, Scenario.BUILD_UP));
        assertEquals(preview(counter, Scenario.DEFENDING), preview(secure, Scenario.DEFENDING));
        assertNotEquals(preview(counter, Scenario.JUST_WON), preview(secure, Scenario.JUST_WON));
    }

    @Test
    void aHighBlockDefendsFurtherUpThePitchThanALowOne() {
        double high = blueOutfieldMeanX(preview(Matches.posture(DEFAULTS, TeamTactics.DefensivePosture.HIGH), Scenario.DEFENDING));
        double low = blueOutfieldMeanX(preview(Matches.posture(DEFAULTS, TeamTactics.DefensivePosture.LOW), Scenario.DEFENDING));
        assertTrue(high > low + 1000, "high block mean x " + high + ", low " + low);
    }
}
