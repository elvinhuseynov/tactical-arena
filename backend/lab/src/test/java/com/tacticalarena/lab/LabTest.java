package com.tacticalarena.lab;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.TeamId;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LabTest {
    @Test
    void estimateUsesSampleStandardErrorOverUnits() {
        Estimate e = Estimate.of(new double[]{0, 1, 0, 1});
        assertEquals(0.5, e.mean(), 1e-12);
        double halfWidth = 1.96 * Math.sqrt((4 * 0.25) / 3 / 4);
        assertEquals(0.5 - halfWidth, e.low(), 1e-12);
        assertEquals(0.5 + halfWidth, e.high(), 1e-12);
        assertTrue(Estimate.of(new double[]{0.9, 0.95, 1.0, 0.92}).excludes(0.5));
    }

    @Test
    void pairsSwapSidesOnTheSameSeedAndRowsReproduceExactly() {
        EngineBalanceConfig config = EngineBalanceConfig.defaults();
        Matchup m = Matchup.of("RANDOM", Archetype.POSSESSION, FormationId.F_4_2_3_1, "COUNTER", Archetype.COUNTER, FormationId.F_4_4_2);
        List<PairedRunner.Game<Void>> games = PairedRunner.run("test", m, 3, 40, config, (match, side) -> null);
        assertEquals(6, games.size());
        for (int p = 0; p < 3; p++) {
            GameRow aBlue = games.get(2 * p).row();
            GameRow aRed = games.get(2 * p + 1).row();
            assertEquals(aBlue.fixtureSeed(), aRed.fixtureSeed());
            assertEquals(TeamId.BLUE, aBlue.sideOfA());
            assertEquals(TeamId.RED, aRed.sideOfA());
            assertEquals("RANDOM", aBlue.policyBlue());
            assertEquals("RANDOM", aRed.policyRed());
            assertEquals("POSSESSION", aRed.squadRed());
            assertEquals(aBlue.policySeedBlue(), aRed.policySeedRed(), "A keeps its policy stream across the swap");

            GameRow replayed = PairedRunner.play("test", m, p, aRed.fixtureSeed(), TeamId.RED, config, (match, side) -> null).row();
            assertArrayEquals(aRed.goals(), replayed.goals());
            assertArrayEquals(aRed.shots(), replayed.shots());
            assertEquals(config.hash(), replayed.configHash());
        }
    }
}
