package com.tacticalarena.engine.pitch;

import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.Zone;

/** Anchor in the team's own frame. Initial anchor and responsibility, not a permanent fixed dot. */
public record FormationSlot(Position position, String role, Zone zone, int x, int y) {
}
