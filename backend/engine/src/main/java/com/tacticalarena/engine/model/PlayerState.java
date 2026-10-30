package com.tacticalarena.engine.model;

/**
 * One of the 22 individually represented footballers.
 *
 * @param slot   index 0..10 into the team's active formation; slot 0 is always the goalkeeper
 * @param zone   current zone in the player's own team perspective
 * @param x      absolute pitch coordinate 0..10000, BLUE attacks toward x = 10000
 * @param y      absolute pitch coordinate 0..10000
 * @param energy bounded 0..10000
 * @param naturalPosition the position the player was picked for; differs from {@code position} only when a lineup
 *                        (D-089) puts him in another slot, whose position and role he then plays
 */
public record PlayerState(
        String id,
        String name,
        TeamId teamId,
        Position position,
        int slot,
        String role,
        Zone zone,
        int x,
        int y,
        int energy,
        Attributes attributes,
        Position naturalPosition) {

    /** A player in his natural position. */
    public PlayerState(String id, String name, TeamId teamId, Position position, int slot, String role, Zone zone, int x, int y,
                       int energy, Attributes attributes) {
        this(id, name, teamId, position, slot, role, zone, x, y, energy, attributes, position);
    }

    public boolean isGoalkeeper() {
        return attributes instanceof KeeperAttributes;
    }
}
