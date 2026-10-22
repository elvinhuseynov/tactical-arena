package com.tacticalarena.engine.pitch;

import com.tacticalarena.engine.model.Band;
import com.tacticalarena.engine.model.FormationId;
import com.tacticalarena.engine.model.Lane;
import com.tacticalarena.engine.model.Position;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.model.Zone;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Formations {
    private static final Map<Band, Integer> BAND_X = new EnumMap<>(Map.of(
            Band.DEFENSIVE, 1800, Band.BUILDUP, 3850, Band.ATTACKING, 6300, Band.FINAL_THIRD, 8400));
    private static final Map<Lane, Integer> LANE_Y = new EnumMap<>(Map.of(
            Lane.LEFT_WIDE, 900, Lane.LEFT_HALF, 3000, Lane.CENTER, 5000, Lane.RIGHT_HALF, 7000, Lane.RIGHT_WIDE, 9100));
    public static final int GOALKEEPER_X = 550;
    /** Anchor x of the back line in every formation. */
    public static final int DEFENSIVE_LINE_X = 1800;

    public static final List<Zone> ALL_ZONES;

    static {
        List<Zone> zones = new ArrayList<>();
        for (Band band : Band.values()) {
            for (Lane lane : Lane.values()) zones.add(new Zone(lane, band));
        }
        ALL_ZONES = List.copyOf(zones);
    }

    private static FormationSlot slot(Position position, Lane lane, Band band, String role) {
        return new FormationSlot(position, role, new Zone(lane, band),
                position == Position.GK ? GOALKEEPER_X : BAND_X.get(band), LANE_Y.get(lane));
    }

    private static FormationSlot slot(Position position, Lane lane, Band band) {
        return slot(position, lane, band, "DEFAULT");
    }

    private static final FormationSlot GK = slot(Position.GK, Lane.CENTER, Band.DEFENSIVE, "GOALKEEPER");
    private static final List<FormationSlot> BACK_FOUR = List.of(
            slot(Position.FB, Lane.LEFT_WIDE, Band.DEFENSIVE), slot(Position.CB, Lane.LEFT_HALF, Band.DEFENSIVE),
            slot(Position.CB, Lane.RIGHT_HALF, Band.DEFENSIVE), slot(Position.FB, Lane.RIGHT_WIDE, Band.DEFENSIVE));

    private static List<FormationSlot> formation(FormationSlot... front) {
        List<FormationSlot> all = new ArrayList<>();
        all.add(GK);
        all.addAll(BACK_FOUR);
        all.addAll(List.of(front));
        return List.copyOf(all);
    }

    private static final Map<FormationId, List<FormationSlot>> SLOTS = new EnumMap<>(Map.of(
            FormationId.F_4_3_3, formation(
                    slot(Position.CM, Lane.LEFT_HALF, Band.BUILDUP), slot(Position.CM, Lane.CENTER, Band.BUILDUP),
                    slot(Position.CM, Lane.RIGHT_HALF, Band.BUILDUP),
                    slot(Position.W, Lane.LEFT_WIDE, Band.ATTACKING), slot(Position.ST, Lane.CENTER, Band.FINAL_THIRD),
                    slot(Position.W, Lane.RIGHT_WIDE, Band.ATTACKING)),
            // 4-4-2 wide players are wide midfielders, not wingers (D-068): they support rather than run the line.
            FormationId.F_4_4_2, formation(
                    slot(Position.CM, Lane.LEFT_WIDE, Band.BUILDUP), slot(Position.CM, Lane.LEFT_HALF, Band.BUILDUP),
                    slot(Position.CM, Lane.RIGHT_HALF, Band.BUILDUP), slot(Position.CM, Lane.RIGHT_WIDE, Band.BUILDUP),
                    slot(Position.ST, Lane.LEFT_HALF, Band.FINAL_THIRD), slot(Position.ST, Lane.RIGHT_HALF, Band.FINAL_THIRD)),
            FormationId.F_4_2_3_1, formation(
                    slot(Position.DM, Lane.LEFT_HALF, Band.BUILDUP), slot(Position.DM, Lane.RIGHT_HALF, Band.BUILDUP),
                    slot(Position.W, Lane.LEFT_WIDE, Band.ATTACKING), slot(Position.AM, Lane.CENTER, Band.ATTACKING),
                    slot(Position.W, Lane.RIGHT_WIDE, Band.ATTACKING), slot(Position.ST, Lane.CENTER, Band.FINAL_THIRD))));

    private Formations() {
    }

    public static List<FormationSlot> slots(FormationId formation) {
        return SLOTS.get(formation);
    }

    /** Absolute coordinates of a slot for the given side (RED is rotated 180°); the zone stays in team frame. */
    public static FormationSlot orient(FormationSlot slot, TeamId side) {
        return side == TeamId.BLUE ? slot
                : new FormationSlot(slot.position(), slot.role(), slot.zone(), Pitch.SIZE - slot.x(), Pitch.SIZE - slot.y());
    }

    public static void assertLegal() {
        for (FormationId id : FormationId.values()) {
            List<FormationSlot> slots = slots(id);
            if (slots.size() != 11 || slots.get(0).position() != Position.GK
                    || slots.stream().filter(s -> s.position() == Position.GK).count() != 1) {
                throw new IllegalStateException("Invalid formation " + id.label());
            }
            Set<Zone> seen = new HashSet<>();
            for (FormationSlot s : slots) {
                if (s.x() < 0 || s.x() > Pitch.SIZE || s.y() < 0 || s.y() > Pitch.SIZE) {
                    throw new IllegalStateException("Bad coordinate in " + id.label());
                }
                if (!seen.add(s.zone())) throw new IllegalStateException("Duplicate zone in " + id.label());
            }
        }
    }
}
