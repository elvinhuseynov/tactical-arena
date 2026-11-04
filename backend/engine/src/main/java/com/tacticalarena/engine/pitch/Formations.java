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
    /**
     * Back three and back five (D-092). Slots 1 to 4 keep the back four's order (left wide, left centre, right centre,
     * right wide) and the extra centre-back is slot 5, so a change of shape between rounds moves as few players as
     * possible. A back three's wing-backs stand in midfield with the ball and drop into a line of five without it; a
     * back five's start in the line and step up a little with the ball.
     */
    private static final FormationSlot CENTRAL_CB = slot(Position.CB, Lane.CENTER, Band.DEFENSIVE);
    private static final int WING_BACK_DROP_X = 1900;
    private static final List<FormationSlot> BACK_THREE = List.of(
            slot(Position.WB, Lane.LEFT_WIDE, Band.BUILDUP).drops(WING_BACK_DROP_X), BACK_FOUR.get(1), BACK_FOUR.get(2),
            slot(Position.WB, Lane.RIGHT_WIDE, Band.BUILDUP).drops(WING_BACK_DROP_X), CENTRAL_CB);
    private static final List<FormationSlot> BACK_FIVE = List.of(
            slot(Position.WB, Lane.LEFT_WIDE, Band.DEFENSIVE).at(2300).drops(DEFENSIVE_LINE_X), BACK_FOUR.get(1),
            BACK_FOUR.get(2), slot(Position.WB, Lane.RIGHT_WIDE, Band.DEFENSIVE).at(2300).drops(DEFENSIVE_LINE_X), CENTRAL_CB);

    private static List<FormationSlot> formation(List<FormationSlot> defence, FormationSlot... front) {
        List<FormationSlot> all = new ArrayList<>();
        all.add(GK);
        all.addAll(defence);
        all.addAll(List.of(front));
        return List.copyOf(all);
    }

    private static List<FormationSlot> formation(FormationSlot... front) {
        return formation(BACK_FOUR, front);
    }

    private static final Map<FormationId, List<FormationSlot>> SLOTS = new EnumMap<>(FormationId.class);

    static {
        SLOTS.put(FormationId.F_4_3_3, formation(
                slot(Position.CM, Lane.LEFT_HALF, Band.BUILDUP), slot(Position.CM, Lane.CENTER, Band.BUILDUP),
                slot(Position.CM, Lane.RIGHT_HALF, Band.BUILDUP),
                slot(Position.W, Lane.LEFT_WIDE, Band.ATTACKING), slot(Position.ST, Lane.CENTER, Band.FINAL_THIRD),
                slot(Position.W, Lane.RIGHT_WIDE, Band.ATTACKING)));
        // 4-4-2 wide players are wide midfielders, not wingers (D-068): they support rather than run the line.
        SLOTS.put(FormationId.F_4_4_2, formation(
                slot(Position.CM, Lane.LEFT_WIDE, Band.BUILDUP), slot(Position.CM, Lane.LEFT_HALF, Band.BUILDUP),
                slot(Position.CM, Lane.RIGHT_HALF, Band.BUILDUP), slot(Position.CM, Lane.RIGHT_WIDE, Band.BUILDUP),
                slot(Position.ST, Lane.LEFT_HALF, Band.FINAL_THIRD), slot(Position.ST, Lane.RIGHT_HALF, Band.FINAL_THIRD)));
        SLOTS.put(FormationId.F_4_2_3_1, formation(
                slot(Position.DM, Lane.LEFT_HALF, Band.BUILDUP), slot(Position.DM, Lane.RIGHT_HALF, Band.BUILDUP),
                slot(Position.W, Lane.LEFT_WIDE, Band.ATTACKING), slot(Position.AM, Lane.CENTER, Band.ATTACKING),
                slot(Position.W, Lane.RIGHT_WIDE, Band.ATTACKING), slot(Position.ST, Lane.CENTER, Band.FINAL_THIRD)));
        // The diamond: a holding midfielder behind two central midfielders and a playmaker; width only from the full-backs.
        SLOTS.put(FormationId.F_4_1_2_1_2, formation(
                slot(Position.DM, Lane.CENTER, Band.BUILDUP).at(3200), slot(Position.CM, Lane.LEFT_HALF, Band.BUILDUP).at(4300),
                slot(Position.CM, Lane.RIGHT_HALF, Band.BUILDUP).at(4300), slot(Position.AM, Lane.CENTER, Band.ATTACKING).at(6000),
                slot(Position.ST, Lane.LEFT_HALF, Band.FINAL_THIRD), slot(Position.ST, Lane.RIGHT_HALF, Band.FINAL_THIRD)));
        // 4-3-3's numbering with a holding midfielder and the wingers level with the central midfielders.
        SLOTS.put(FormationId.F_4_1_4_1, formation(
                slot(Position.DM, Lane.CENTER, Band.BUILDUP).at(3300), slot(Position.CM, Lane.LEFT_HALF, Band.BUILDUP).at(4500),
                slot(Position.CM, Lane.RIGHT_HALF, Band.BUILDUP).at(4500), slot(Position.W, Lane.LEFT_WIDE, Band.BUILDUP).at(4800),
                slot(Position.ST, Lane.CENTER, Band.FINAL_THIRD), slot(Position.W, Lane.RIGHT_WIDE, Band.BUILDUP).at(4800)));
        SLOTS.put(FormationId.F_3_5_2, formation(BACK_THREE,
                slot(Position.CM, Lane.LEFT_HALF, Band.BUILDUP), slot(Position.DM, Lane.CENTER, Band.BUILDUP).at(3300),
                slot(Position.CM, Lane.RIGHT_HALF, Band.BUILDUP),
                slot(Position.ST, Lane.LEFT_HALF, Band.FINAL_THIRD), slot(Position.ST, Lane.RIGHT_HALF, Band.FINAL_THIRD)));
        SLOTS.put(FormationId.F_3_4_3, formation(BACK_THREE,
                slot(Position.CM, Lane.LEFT_HALF, Band.BUILDUP), slot(Position.CM, Lane.RIGHT_HALF, Band.BUILDUP),
                slot(Position.W, Lane.LEFT_WIDE, Band.ATTACKING), slot(Position.ST, Lane.CENTER, Band.FINAL_THIRD),
                slot(Position.W, Lane.RIGHT_WIDE, Band.ATTACKING)));
        SLOTS.put(FormationId.F_5_3_2, formation(BACK_FIVE,
                slot(Position.CM, Lane.LEFT_HALF, Band.BUILDUP), slot(Position.CM, Lane.CENTER, Band.BUILDUP),
                slot(Position.CM, Lane.RIGHT_HALF, Band.BUILDUP),
                slot(Position.ST, Lane.LEFT_HALF, Band.FINAL_THIRD), slot(Position.ST, Lane.RIGHT_HALF, Band.FINAL_THIRD)));
        SLOTS.put(FormationId.F_5_4_1, formation(BACK_FIVE,
                slot(Position.CM, Lane.LEFT_HALF, Band.BUILDUP), slot(Position.CM, Lane.RIGHT_HALF, Band.BUILDUP),
                slot(Position.W, Lane.LEFT_WIDE, Band.BUILDUP).at(4600), slot(Position.ST, Lane.CENTER, Band.FINAL_THIRD),
                slot(Position.W, Lane.RIGHT_WIDE, Band.BUILDUP).at(4600)));
    }

    private Formations() {
    }

    public static List<FormationSlot> slots(FormationId formation) {
        return SLOTS.get(formation);
    }

    /** Absolute coordinates of a slot for the given side (RED is rotated 180°); the zone stays in team frame. */
    public static FormationSlot orient(FormationSlot slot, TeamId side) {
        return side == TeamId.BLUE ? slot
                : new FormationSlot(slot.position(), slot.role(), slot.zone(), Pitch.SIZE - slot.x(), Pitch.SIZE - slot.y(),
                        Pitch.SIZE - slot.outX());
    }

    public static void assertLegal() {
        for (FormationId id : FormationId.values()) {
            List<FormationSlot> slots = slots(id);
            if (slots == null || slots.size() != 11 || slots.get(0).position() != Position.GK
                    || slots.stream().filter(s -> s.position() == Position.GK).count() != 1) {
                throw new IllegalStateException("Invalid formation " + id.label());
            }
            Set<Zone> seen = new HashSet<>();
            for (FormationSlot s : slots) {
                if (s.x() < 0 || s.x() > Pitch.SIZE || s.y() < 0 || s.y() > Pitch.SIZE || s.outX() < 0 || s.outX() > Pitch.SIZE) {
                    throw new IllegalStateException("Bad coordinate in " + id.label());
                }
                // Outfield slots each own a zone; the keeper shares the centre of his box with a back three's or five's
                // central centre-back (D-092).
                if (s.position() != Position.GK && !seen.add(s.zone())) {
                    throw new IllegalStateException("Duplicate zone in " + id.label());
                }
                if (!Pitch.zoneOf(TeamId.BLUE, s.x(), s.y()).equals(s.zone())) {
                    throw new IllegalStateException("Slot anchor outside its zone in " + id.label());
                }
            }
        }
    }
}
