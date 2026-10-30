package com.tacticalarena.api.rooms;

import com.tacticalarena.engine.data.Archetype;

import java.util.List;

/**
 * One manager's side of a two-manager match (D-091): a display name and the squad, formation and lineup he picks
 * before kick-off. Orders come later, one round at a time.
 *
 * @param lineup player ids in formation-slot order, keeper first (D-089); null keeps everyone in his own slot
 */
public record RoomSide(String name, Archetype squad, String formation, List<String> lineup) {
}
