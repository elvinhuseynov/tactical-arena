package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;

import java.lang.reflect.RecordComponent;
import java.util.List;

/** Hand-placed situations for scenario tests. Blue attacks toward x = 10000, so Blue's frame is absolute x. */
final class Scenes {
    static final double M = 10000 / 105.0;

    private Scenes() {
    }

    /**
     * Mirrored fixture with Blue's after-regain order set; Blue's outfielders wait deep in their own half and Red's deep
     * in theirs, so only the players a test moves are near the action.
     */
    static Sim cleared(EngineBalanceConfig config, TeamTactics.AfterRegain blueRegain) {
        MatchState s = Matches.mirroredFixture(7);
        ManagerOrders blue = s.activeOrders().get(TeamId.BLUE);
        Sim sim = new Sim(s, s.activeOrders().with(TeamId.BLUE, blue.withTactics(Matches.regain(blue.tactics(), blueRegain))), config);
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

    static Body player(Sim sim, TeamId team, Position position, int nth) {
        return sim.team(team).stream().filter(b -> b.position() == position).toList().get(nth);
    }

    /** Outfielders of {@code team} not in {@code except}, in squad order. */
    static List<Body> others(Sim sim, TeamId team, List<Body> except) {
        return sim.team(team).stream().filter(b -> !b.keeper() && !except.contains(b)).toList();
    }

    static void place(Body b, double x, double y) {
        b.x = x;
        b.y = y;
    }

    static void possess(Sim sim, Body holder) {
        sim.holder = holder;
        sim.possession = holder.team;
        sim.ballX = holder.x;
        sim.ballY = holder.y;
    }

    /** {@code config} with the one section of {@code section}'s type replaced. */
    static EngineBalanceConfig with(EngineBalanceConfig config, Record section) {
        try {
            RecordComponent[] cs = EngineBalanceConfig.class.getRecordComponents();
            Object[] args = new Object[cs.length];
            Class<?>[] types = new Class<?>[cs.length];
            for (int i = 0; i < cs.length; i++) {
                types[i] = cs[i].getType();
                args[i] = cs[i].getType() == section.getClass() ? section : cs[i].getAccessor().invoke(config);
            }
            return EngineBalanceConfig.class.getDeclaredConstructor(types).newInstance(args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static Option pass(Sim sim, Body holder, Body receiver) {
        return Options.generate(sim, holder).stream().filter(o -> o.kind().isPass() && o.kind() != Option.Kind.THROUGH_BALL
                && o.receiver() == receiver).findFirst().orElseThrow();
    }
}
