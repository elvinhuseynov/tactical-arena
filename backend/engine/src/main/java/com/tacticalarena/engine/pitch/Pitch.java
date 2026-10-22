package com.tacticalarena.engine.pitch;

import com.tacticalarena.engine.model.Band;
import com.tacticalarena.engine.model.Lane;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.Zone;

/**
 * 20-zone logical pitch on normalized integer coordinates 0..10000 (display reference 105 m × 68 m).
 *
 * <p>Absolute frame: BLUE defends x = 0 and attacks x = 10000. RED is stored as a 180° rotation, so a
 * team's own frame ("relative" coordinates) always has its own goal at x = 0 and its left at low y.
 * {@link Zone}s are always expressed in the owning team's own frame.
 */
public final class Pitch {
    public static final int SIZE = 10000;
    public static final double LENGTH_M = 105.0;
    public static final double WIDTH_M = 68.0;
    public static final double GOAL_WIDTH_M = 7.32;

    /** Band upper bounds (exclusive) in the team's own frame. */
    private static final int[] BAND_EDGES = {2800, 5000, 7400};
    private static final int[] LANE_EDGES = {2000, 4000, 6000, 8000};

    private Pitch() {
    }

    /** Converts an absolute coordinate into the team's own frame, or back (the transform is its own inverse). */
    public static double rel(TeamId team, double coordinate) {
        return team == TeamId.BLUE ? coordinate : SIZE - coordinate;
    }

    public static Zone zoneOf(TeamId team, double absX, double absY) {
        return new Zone(laneOf(rel(team, absY)), bandOf(rel(team, absX)));
    }

    public static Band bandOf(double relX) {
        for (int i = 0; i < BAND_EDGES.length; i++) {
            if (relX < BAND_EDGES[i]) return Band.values()[i];
        }
        return Band.FINAL_THIRD;
    }

    public static Lane laneOf(double relY) {
        for (int i = 0; i < LANE_EDGES.length; i++) {
            if (relY < LANE_EDGES[i]) return Lane.values()[i];
        }
        return Lane.RIGHT_WIDE;
    }

    public static double meters(double x1, double y1, double x2, double y2) {
        double dx = (x2 - x1) * LENGTH_M / SIZE;
        double dy = (y2 - y1) * WIDTH_M / SIZE;
        return StrictMath.sqrt(dx * dx + dy * dy);
    }

    public static double unitsX(double meters) {
        return meters * SIZE / LENGTH_M;
    }

    /** Distance in meters from point P to segment AB, all absolute coordinates. */
    public static double metersToSegment(double px, double py, double ax, double ay, double bx, double by) {
        double t = projection(px, py, ax, ay, bx, by);
        return meters(px, py, ax + t * (bx - ax), ay + t * (by - ay));
    }

    /** Clamped 0..1 position along AB of the closest point to P, measured in metric space. */
    public static double projection(double px, double py, double ax, double ay, double bx, double by) {
        double sx = LENGTH_M / SIZE;
        double sy = WIDTH_M / SIZE;
        double abx = (bx - ax) * sx;
        double aby = (by - ay) * sy;
        double len2 = abx * abx + aby * aby;
        if (len2 == 0) return 0;
        double t = (((px - ax) * sx) * abx + ((py - ay) * sy) * aby) / len2;
        return Math.max(0, Math.min(1, t));
    }

    public static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
