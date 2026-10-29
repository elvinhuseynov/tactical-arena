package com.tacticalarena.api.matches;

import com.tacticalarena.engine.model.PublicMatchView;

/**
 * The latest round of a match played round by round: public shapes only, the bot's orders stay hidden until the
 * full-time reveal.
 *
 * @param roundIndex zero-based index of {@code round}
 */
public record PlayRound(String engineVersion, String balanceVersion, long seed, PublicMatchView kickoff, int roundIndex,
                        MatchReplay.Round round) {
}
