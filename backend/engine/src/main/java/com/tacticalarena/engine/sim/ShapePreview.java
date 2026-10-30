package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.data.Squads;
import com.tacticalarena.engine.data.Squads.FixtureOptions;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.ManagerOrders;
import com.tacticalarena.engine.model.MatchState;
import com.tacticalarena.engine.model.PerTeam;
import com.tacticalarena.engine.model.Point;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.TargetedOrder;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.TeamTactics;

import java.util.List;

/**
 * Read-only planning aid (D-090): where the engine's own positioning sends each player in a sample situation, for one
 * side's orders. The side is Blue; the opponent is a Balanced 4-3-3 on the engine's default orders, never anyone's
 * hidden orders. Nothing is simulated: players stand at their formation spots, the ball is placed, and
 * {@link Positioning#assignTargets} runs once.
 */
public final class ShapePreview {
    private ShapePreview() {
    }

    public enum Scenario {
        /** Blue's centre-back has the ball 20 m from his own goal. */
        BUILD_UP,
        /** Red's central midfielder has the ball in Blue's half. */
        DEFENDING,
        /** Blue has just won the ball in midfield from a Red side that had pushed forward. */
        JUST_WON
    }

    public record Target(String playerId, int x, int y) {
    }

    /** @param ball absolute engine coordinates, as are the targets */
    public record Result(Scenario scenario, Point ball, List<Target> players) {
    }

    public static Result preview(Archetype squad, FormationId formation, TeamTactics tactics, Scenario scenario,
                                 EngineBalanceConfig config) {
        MatchState fixture = Squads.createFixture(new FixtureOptions(squad, Archetype.BALANCED, formation, FormationId.F_4_3_3, 1));
        PerTeam<ManagerOrders> orders = PerTeam.of(new ManagerOrders(formation, tactics, TargetedOrder.NONE),
                ManagerOrders.defaults(FormationId.F_4_3_3));
        Sim sim = new Sim(fixture, orders, config);
        Body holder = switch (scenario) {
            case BUILD_UP -> place(first(sim, TeamId.BLUE, Position.CB), 1900, 3600);
            case DEFENDING -> place(first(sim, TeamId.RED, Position.CM), 3600, 6200);
            case JUST_WON -> {
                // The opponent was attacking: its midfielders and forwards are caught in Blue's half, behind the ball.
                int i = 0;
                for (Body b : sim.team(TeamId.RED)) {
                    if (b.keeper() || b.position().isDefender()) continue;
                    place(b, 2600 + 250 * (i % 3), 1500 + 1400 * i);
                    i++;
                }
                yield place(first(sim, TeamId.BLUE, Position.CM), 4300, 5000);
            }
        };
        sim.holder = holder;
        sim.possession = holder.team;
        sim.ballX = holder.x;
        sim.ballY = holder.y;
        if (scenario == Scenario.JUST_WON) sim.markRegain(TeamId.BLUE);
        Positioning.assignTargets(sim);
        List<Target> targets = sim.bodies.stream()
                .map(b -> new Target(b.id(), (int) Math.round(b == holder ? b.x : b.targetX), (int) Math.round(b == holder ? b.y : b.targetY)))
                .toList();
        return new Result(scenario, new Point((int) Math.round(holder.x), (int) Math.round(holder.y)), targets);
    }

    private static Body first(Sim sim, TeamId team, Position position) {
        return sim.team(team).stream().filter(b -> b.position() == position).findFirst()
                .orElseGet(() -> sim.team(team).stream().filter(b -> !b.keeper() && !b.position().isDefender()).findFirst().orElseThrow());
    }

    private static Body place(Body b, double x, double y) {
        b.x = x;
        b.y = y;
        return b;
    }
}
