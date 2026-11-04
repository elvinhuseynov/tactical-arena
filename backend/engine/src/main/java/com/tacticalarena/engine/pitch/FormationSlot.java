package com.tacticalarena.engine.pitch;

import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.Zone;

/**
 * Anchor in the team's own frame. Initial anchor and responsibility, not a permanent fixed dot.
 *
 * @param outX anchor x out of possession; differs from {@code x} only for a wing-back who drops into the back line (D-092)
 */
public record FormationSlot(Position position, String role, Zone zone, int x, int y, int outX) {
    public FormationSlot(Position position, String role, Zone zone, int x, int y) {
        this(position, role, zone, x, y, x);
    }

    /** This slot at another depth within its band, in and out of possession. */
    public FormationSlot at(int newX) {
        return new FormationSlot(position, role, zone, newX, y, newX);
    }

    /** This slot dropping to {@code newOutX} out of possession. */
    public FormationSlot drops(int newOutX) {
        return new FormationSlot(position, role, zone, x, y, newOutX);
    }
}
