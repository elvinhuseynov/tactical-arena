package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.TeamId;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * D-085: local numerical superiority. Hand-placed situations with everyone else far from the ball, so only the
 * players named in each test matter. Blue attacks toward x = 10000.
 */
class LocalOverloadTest {
    private static final double M = 10000 / 105.0;

    /** Blue's outfielders wait deep in their own half and Red's deep in theirs, all over 25 m from the action. */
    private static Sim clearedPitch() {
        MatchState s = Matches.mirroredFixture(7);
        Sim sim = new Sim(s, s.activeOrders(), Matches.MECHANICS_ON);
        int i = 0;
        for (Body b : sim.team(TeamId.BLUE)) {
            b.x = 300;
            b.y = 500 + 800 * i++;
        }
        i = 0;
        for (Body b : sim.team(TeamId.RED)) {
            b.x = 9700;
            b.y = 500 + 800 * i++;
        }
        return sim;
    }

    private static Body outfield(Sim sim, TeamId team, int index) {
        return sim.team(team).stream().filter(b -> !b.keeper()).toList().get(index);
    }

    private static double passSuccess(Sim sim, Body holder, Body receiver) {
        sim.holder = holder;
        sim.ballX = holder.x;
        sim.ballY = holder.y;
        return Options.generate(sim, holder).stream().filter(o -> o.kind().isPass() && o.receiver() == receiver)
                .mapToDouble(Option::success).max().orElseThrow();
    }

    @Test
    void aDefenderAlreadyBeatenPressesLessThanOneGoalSide() {
        Sim sim = clearedPitch();
        Body receiver = outfield(sim, TeamId.BLUE, 5);
        receiver.x = 6000;
        receiver.y = 5000;
        Body defender = outfield(sim, TeamId.RED, 2);
        defender.y = 5000;
        defender.x = 6000 + 4 * M;
        double goalSide = sim.pressureOn(receiver);
        defender.x = 6000 - 4 * M;
        double beaten = sim.pressureOn(receiver);
        assertTrue(goalSide > 0, "the goal-side defender should press");
        assertTrue(beaten < 0.7 * goalSide, "beaten " + beaten + " vs goal-side " + goalSide);
    }

    @Test
    void aFasterChaserRecoversMorePressureThanASlowerOne() {
        Sim sim = clearedPitch();
        Body receiver = outfield(sim, TeamId.BLUE, 5);
        receiver.x = 6000;
        receiver.y = 5000;
        List<Body> reds = sim.team(TeamId.RED).stream().filter(b -> !b.keeper()).sorted(Comparator.comparingInt(Body::pace)).toList();
        double[] ratio = new double[2];
        for (int k = 0; k < 2; k++) {
            Body d = k == 0 ? reds.get(0) : reds.get(reds.size() - 1);
            double home = d.x;
            d.y = 5000;
            d.x = 6000 + 4 * M;
            double front = sim.pressureOn(receiver);
            d.x = 6000 - 4 * M;
            ratio[k] = sim.pressureOn(receiver) / front;
            d.x = home;
            d.y = 9000;
        }
        assertTrue(reds.get(reds.size() - 1).pace() > reds.get(0).pace(), "squad needs a pace spread");
        assertTrue(ratio[1] > ratio[0], "slow chaser keeps " + ratio[0] + " of his pressure, fast " + ratio[1]);
    }

    @Test
    void supportAroundTheReceiverMakesThePassMoreLikelyToArrive() {
        Sim sim = clearedPitch();
        Body holder = outfield(sim, TeamId.BLUE, 5);
        holder.x = 4800;
        holder.y = 5000;
        Body receiver = outfield(sim, TeamId.BLUE, 6);
        receiver.x = 6200;
        receiver.y = 6200;
        Body marker = outfield(sim, TeamId.RED, 2);
        marker.x = 6200 + 6 * M;
        marker.y = 6200;
        double alone = passSuccess(sim, holder, receiver);
        Body s1 = outfield(sim, TeamId.BLUE, 7);
        s1.x = 6400;
        s1.y = 7300;
        Body s2 = outfield(sim, TeamId.BLUE, 8);
        s2.x = 6900;
        s2.y = 5600;
        double supported = passSuccess(sim, holder, receiver);
        assertTrue(supported > alone + 0.01, "alone " + alone + ", with two supporting teammates " + supported);
    }

    @Test
    void coverBehindTheFirstDefenderMakesThePassHarder() {
        Sim sim = clearedPitch();
        Body holder = outfield(sim, TeamId.BLUE, 5);
        holder.x = 4800;
        holder.y = 5000;
        Body receiver = outfield(sim, TeamId.BLUE, 6);
        receiver.x = 6200;
        receiver.y = 6200;
        Body marker = outfield(sim, TeamId.RED, 2);
        marker.x = 6200 + 6 * M;
        marker.y = 6200;
        double open = passSuccess(sim, holder, receiver);
        // Two covering defenders 11-12 m goal-side: outside the 8 m pressure radius, but there to stop the next action.
        Body c1 = outfield(sim, TeamId.RED, 3);
        c1.x = 6200 + 11 * M;
        c1.y = 5200;
        Body c2 = outfield(sim, TeamId.RED, 4);
        c2.x = 6200 + 12 * M;
        c2.y = 7300;
        double covered = passSuccess(sim, holder, receiver);
        assertTrue(covered < open - 0.01, "open " + open + ", with two covering defenders " + covered);
    }
}
