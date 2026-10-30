package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.config.EngineBalanceConfig;
import com.tacticalarena.engine.model.KeeperAttributes;
import com.tacticalarena.engine.model.OutfieldAttributes;
import com.tacticalarena.engine.model.PlayerState;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.pitch.Pitch;

/** Mutable working copy of one footballer, local to a single round. Coordinates are absolute. */
final class Body {
    final PlayerState base;
    final TeamId team;
    final EngineBalanceConfig config;
    double x;
    double y;
    double energy;
    double targetX;
    double targetY;
    boolean sprinting;
    /** This assignment's target must not be moved by teammate spacing: the engaging presser or a man-marker (D-080). */
    boolean anchored;
    /** Pressing the ball in this assignment (D-080 roles). */
    boolean pressing;
    /** Left behind by the ball while pressing: reacts late on his next move (D-083). */
    boolean bypassed;
    boolean tiringReported;
    /** Last movement step, for the viewer track only: seconds before moving off and speed in m/s. */
    double motionDelay;
    double motionSpeed;

    Body(PlayerState base, EngineBalanceConfig config) {
        this.base = base;
        this.team = base.teamId();
        this.config = config;
        this.x = base.x();
        this.y = base.y();
        this.energy = base.energy();
        this.targetX = x;
        this.targetY = y;
        this.tiringReported = base.energy() < config.stamina().tiringThreshold();
    }

    String id() {
        return base.id();
    }

    Position position() {
        return base.position();
    }

    boolean keeper() {
        return base.isGoalkeeper();
    }

    double relX() {
        return Pitch.rel(team, x);
    }

    double relY() {
        return Pitch.rel(team, y);
    }

    private OutfieldAttributes out() {
        return base.attributes() instanceof OutfieldAttributes o ? o : null;
    }

    KeeperAttributes gk() {
        return base.attributes() instanceof KeeperAttributes k ? k : null;
    }

    int pace() {
        return keeper() ? config.keeperProxies().pace() : out().pace();
    }

    int passing() {
        return keeper() ? gk().distribution() : out().passing();
    }

    int ballControl() {
        return keeper() ? gk().handling() : out().ballControl();
    }

    int finishing() {
        return keeper() ? config.keeperProxies().finishing() : out().finishing();
    }

    /** In the air a keeper catches, so his handling stands in for heading. */
    int heading() {
        return keeper() ? gk().handling() : out().heading();
    }

    int defending() {
        return keeper() ? 0 : out().defending();
    }

    int stamina() {
        return keeper() ? config.keeperProxies().stamina() : out().stamina();
    }

    /** 1.0 while fresh; falls linearly to (1 − fatigueMaxPenalty) as energy goes from the onset to zero. */
    double fitness() {
        EngineBalanceConfig.Stamina s = config.stamina();
        double frac = energy / 10000.0;
        return 1 - s.fatigueMaxPenalty() * Math.max(0, s.fatigueOnset() - frac) / s.fatigueOnset();
    }

    /** Top running speed in m/s. */
    double topSpeed() {
        EngineBalanceConfig.Movement m = config.movement();
        return (m.speedBaseMps() + m.speedPaceMps() * pace() / 100.0) * fitness();
    }
}
