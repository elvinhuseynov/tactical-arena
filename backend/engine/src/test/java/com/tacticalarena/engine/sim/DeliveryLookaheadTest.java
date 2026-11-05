package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** D-097: a pass is worth what the receiver can deliver from there, not only the shot he could take. */
class DeliveryLookaheadTest {
    private static EngineBalanceConfig lookahead(double w) {
        EngineBalanceConfig.Crossing c = Matches.CONFIG.crossing();
        return Scenes.with(Matches.CONFIG, new EngineBalanceConfig.Crossing(c.minRelX(), c.accuracyBias(), c.skill(), c.pressure(),
                c.lengthPer10m(), c.duelBias(), c.choiceBias(), c.cutBackMinRelX(), w));
    }

    /** Blue's midfielder on the ball; a winger wide near the box, a striker at the penalty spot, a teammate in midfield. */
    private static Sim scene(EngineBalanceConfig config) {
        Sim sim = Scenes.cleared(config, TeamTactics.AfterRegain.SECURE);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.CM, 0), 6500, 5000);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.W, 0), 8300, 1200);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.ST, 0), 8900, 5000);
        Scenes.place(Scenes.player(sim, TeamId.BLUE, Position.CM, 1), 6000, 7500);
        Scenes.possess(sim, Scenes.player(sim, TeamId.BLUE, Position.CM, 0));
        return sim;
    }

    @Test
    void aWideReceiverNearTheBoxHasADeliveryAndOneInMidfieldDoesNot() {
        Sim sim = scene(Matches.CONFIG);
        double line = Positioning.offsideLine(sim, TeamId.RED);
        double wide = Options.deliveryValue(sim, Scenes.player(sim, TeamId.BLUE, Position.W, 0), line);
        double midfield = Options.deliveryValue(sim, Scenes.player(sim, TeamId.BLUE, Position.CM, 1), line);
        assertTrue(wide > 0, "winger near the box can cross: " + wide);
        assertEquals(0, midfield, "a midfielder at x 6000 has no delivery");
    }

    @Test
    void theLookaheadRaisesTheWidePassButNeitherItsSuccessNorAPassWithoutADelivery() {
        Sim off = scene(lookahead(0));
        Sim on = scene(lookahead(0.5));
        Body hOff = off.holder;
        Body hOn = on.holder;
        Option wideOff = Scenes.pass(off, hOff, Scenes.player(off, TeamId.BLUE, Position.W, 0));
        Option wideOn = Scenes.pass(on, hOn, Scenes.player(on, TeamId.BLUE, Position.W, 0));
        assertTrue(wideOn.utility() > wideOff.utility(), "wide pass " + wideOff.utility() + " -> " + wideOn.utility());
        assertEquals(wideOff.success(), wideOn.success(), "what a player tries changes, not whether it succeeds");
        Option midOff = Scenes.pass(off, hOff, Scenes.player(off, TeamId.BLUE, Position.CM, 1));
        Option midOn = Scenes.pass(on, hOn, Scenes.player(on, TeamId.BLUE, Position.CM, 1));
        assertEquals(midOff.utility(), midOn.utility(), "no delivery from midfield, no change");
    }
}
