package com.tacticalarena.engine.model;

import java.util.List;
import java.util.SortedMap;

/**
 * A public-safe, evidence-carrying event. Evidence values are String, Integer, Double or Boolean and
 * describe only observable circumstances; never tactics or RNG internals.
 *
 * @param causeEventId for GOAL/SAVE the originating SHOT; for INTERCEPTION/TURNOVER the lost action
 */
public record MatchEvent(
        String id,
        int second,
        int sequence,
        EventType type,
        TeamId teamId,
        String actorId,
        String targetId,
        Point from,
        Point to,
        String causeEventId,
        SortedMap<String, Object> evidence,
        List<String> reasonCodes) {
}
