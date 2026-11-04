package com.tacticalarena.engine.model;

import java.util.List;

/**
 * A side's substitutes (D-094). Public: benches are announced before kick-off, and every substitution is seen when it
 * is made. A player who comes off does not return, so he is in neither the eleven nor the bench.
 *
 * @param players  substitutes still available
 * @param used     substitutions made so far
 * @param windows  round breaks at which this side has substituted (half-time not counted)
 */
public record Bench(List<Player> players, int used, int windows) {
    public static final Bench EMPTY = new Bench(List.of(), 0, 0);

    public Bench {
        players = List.copyOf(players);
    }

    /** A substitute as he will play: his own position and ratings, and a full tank. */
    public record Player(String id, String name, Position position, Attributes attributes) {
        public boolean isGoalkeeper() {
            return attributes instanceof KeeperAttributes;
        }
    }
}
