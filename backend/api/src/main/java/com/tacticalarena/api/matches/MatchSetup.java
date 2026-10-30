package com.tacticalarena.api.matches;

import com.tacticalarena.engine.data.Archetype;
import com.tacticalarena.engine.model.TeamTactics;

import java.util.List;

/**
 * Everything needed to reproduce one match: the fixture seed plus each side's squad, formation and controller.
 * Re-sending the same setup replays the identical match, which is how the full-time reveal is served without
 * storing matches.
 */
public record MatchSetup(long seed, SideSetup blue, SideSetup red) {

    /**
     * @param controller {@code MANUAL} plays {@code tactics} for all ten rounds; otherwise a bot policy name
     *                   (PASSIVE, REACTIVE, COUNTER, RANDOM) that starts from {@code tactics} and may change them
     * @param tactics    starting plan; null means the engine defaults
     * @param targeted   null means no targeted order
     * @param policySeed only used by RANDOM; null means 0
     * @param lineup     the side's player ids in formation-slot order, keeper first (D-089); null keeps everyone in the
     *                   slot he was picked for
     */
    public record SideSetup(Archetype squad, String formation, String controller, TeamTactics tactics,
                            TargetedInput targeted, Long policySeed, List<String> lineup) {
    }

    public record TargetedInput(Kind kind, String playerId) {
        public enum Kind { NONE, MARK_PLAYER, TARGET_DEFENDER }
    }
}
