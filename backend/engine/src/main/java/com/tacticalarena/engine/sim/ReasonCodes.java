package com.tacticalarena.engine.sim;

import com.tacticalarena.engine.model.Band;
import com.tacticalarena.engine.model.EventType;
import com.tacticalarena.engine.model.MatchEvent;
import com.tacticalarena.engine.model.Point;
import com.tacticalarena.engine.model.TeamId;
import com.tacticalarena.engine.pitch.Pitch;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;

/**
 * TA-012: reason codes are derived only from recorded event evidence (observable circumstances), never from
 * either manager's orders. They describe association, not sole cause (03_ENGINE_SPEC §7).
 */
public final class ReasonCodes {
    private static final Map<String, String> TEXT = Map.ofEntries(
            Map.entry("PRESSURE_CAUSED_RISKY_PASS", "Heavy pressure on the passer preceded a pass that was cut out."),
            Map.entry("PASSING_LANE_BLOCKED", "An opponent stood close to the passing lane and won the ball."),
            Map.entry("LONG_BALL_CONTESTED", "A long ball was contested and the opponent arrived first."),
            Map.entry("OFFSIDE_ON_RUN_BEHIND", "The runner was beyond the second-last defender when the pass was played."),
            Map.entry("SPACE_BEHIND_LINE_EXPLOITED", "The receiver got behind the back line and collected a pass into space."),
            Map.entry("PLAY_SWITCHED", "The ball was switched across the pitch to the far side."),
            Map.entry("DEFENDER_BEATEN_ON_CARRY", "The carrier advanced past a nearby defender."),
            Map.entry("TACKLED_UNDER_PRESSURE", "The carrier was closed down and lost the ball."),
            Map.entry("HIGH_REGAIN", "The ball was won in the opponent's half."),
            Map.entry("DANGEROUS_TURNOVER", "The side that lost the ball gave it away in its own defensive third."),
            Map.entry("LONG_RANGE_ATTEMPT", "A shot was taken from long range."),
            Map.entry("SHOT_UNDER_PRESSURE", "The shooter was under close pressure."),
            Map.entry("HIGH_QUALITY_CHANCE", "A clear chance from a good position."),
            Map.entry("QUICK_ATTACK_AFTER_REGAIN", "The shot came within seconds of winning the ball."),
            Map.entry("KEEPER_SAVE", "The goalkeeper saved and held the shot."),
            Map.entry("REBOUND_CONCEDED", "The goalkeeper saved but could not hold the ball."),
            Map.entry("GOAL_SCORED", "Goal."),
            Map.entry("KICKOFF", "Kickoff."),
            Map.entry("GOAL_KICK", "Goal kick after the shot went wide."),
            Map.entry("OFFSIDE_FREE_KICK", "Free kick for offside."),
            Map.entry("THROW_IN", "Throw-in."),
            Map.entry("CLEARED_TO_TOUCH", "Under pressure, the ball was cleared into touch."),
            Map.entry("OUTLET_BALL_WON", "A long ball out of defence found the forward, who held it up."),
            Map.entry("CORNER", "Corner kick."),
            Map.entry("FREE_KICK", "Free kick."),
            Map.entry("PENALTY", "Penalty kick."),
            Map.entry("FOUL_IN_CHALLENGE", "The carrier was fouled in the challenge."),
            Map.entry("SET_PIECE_DELIVERY_WON", "The set-piece delivery found an attacker."),
            Map.entry("SET_PIECE_DEFENDED", "The delivery was headed clear."),
            Map.entry("SET_PIECE_CHANCE", "A chance from a set piece."),
            Map.entry("HEADER", "A headed attempt."),
            Map.entry("DEFLECTED_FOR_CORNER", "The shot was deflected behind for a corner."),
            Map.entry("PARRIED_FOR_CORNER", "The goalkeeper parried the shot behind for a corner."),
            Map.entry("PLAYER_TIRING", "The player's energy has dropped noticeably."),
            Map.entry("SUBSTITUTION", "A substitute came on in place of a teammate."));

    private ReasonCodes() {
    }

    public static String text(String code) {
        return TEXT.getOrDefault(code, code);
    }

    /** One sentence from where a ball-winning event actually happened, naming both sides (no "the team"). */
    static String regainText(MatchEvent e) {
        TeamId winner = e.teamId();
        TeamId loser = winner.opponent();
        Point at = e.to() != null ? e.to() : e.from();
        long metres = Math.round(Pitch.rel(loser, at.x()) * Pitch.LENGTH_M / Pitch.SIZE);
        String verb = e.type() == EventType.INTERCEPTION ? "intercepted the ball" : "won the ball";
        String where = Pitch.bandOf(Pitch.rel(loser, at.x())) == Band.DEFENSIVE
                ? ", inside " + name(loser) + "'s defensive third"
                : "";
        return name(winner) + " " + verb + " " + metres + " m from " + name(loser) + "'s goal" + where + ".";
    }

    private static String name(TeamId team) {
        return team == TeamId.BLUE ? "Blue" : "Red";
    }

    private static boolean flag(SortedMap<String, Object> e, String key) {
        return Boolean.TRUE.equals(e.get(key));
    }

    private static double num(SortedMap<String, Object> e, String key) {
        Object v = e.get(key);
        return v instanceof Number n ? n.doubleValue() : Double.NaN;
    }

    static List<String> derive(EventType type, SortedMap<String, Object> e) {
        List<String> codes = new ArrayList<>();
        switch (type) {
            case PASS -> {
                String passType = String.valueOf(e.get("passType"));
                boolean completed = flag(e, "completed");
                if (flag(e, "offside")) {
                    codes.add("OFFSIDE_ON_RUN_BEHIND");
                } else if (passType.equals("CROSS")) {
                    codes.add(completed ? "SET_PIECE_DELIVERY_WON" : "SET_PIECE_DEFENDED");
                } else if (!completed) {
                    if (num(e, "passerPressure") >= 0.8) codes.add("PRESSURE_CAUSED_RISKY_PASS");
                    if (num(e, "laneOpenness") < 0.4) codes.add("PASSING_LANE_BLOCKED");
                    if (passType.equals("LONG") || passType.equals("CLEARANCE")) codes.add("LONG_BALL_CONTESTED");
                } else if (passType.equals("TOUCH")) {
                    codes.add("CLEARED_TO_TOUCH");
                } else if (passType.equals("CLEARANCE") && flag(e, "outlet")) {
                    codes.add("OUTLET_BALL_WON");
                } else if (passType.equals("THROUGH")) {
                    codes.add("SPACE_BEHIND_LINE_EXPLOITED");
                } else if (passType.equals("SWITCH")) {
                    codes.add("PLAY_SWITCHED");
                }
            }
            case DRIBBLE -> {
                boolean advance = "ADVANCE".equals(e.get("carryType"));
                if (flag(e, "foul")) codes.add("FOUL_IN_CHALLENGE");
                else if (!flag(e, "completed")) codes.add("TACKLED_UNDER_PRESSURE");
                else if (advance && num(e, "nearestDefenderMeters") < 3) codes.add("DEFENDER_BEATEN_ON_CARRY");
            }
            case INTERCEPTION, TURNOVER -> {
                Object regainBand = e.get("regainBand");
                if ("ATTACKING".equals(regainBand) || "FINAL_THIRD".equals(regainBand)) codes.add("HIGH_REGAIN");
                if ("DEFENSIVE".equals(e.get("lostBand"))) codes.add("DANGEROUS_TURNOVER");
            }
            case SHOT -> {
                if (num(e, "distanceMeters") > 20) codes.add("LONG_RANGE_ATTEMPT");
                if (num(e, "pressure") >= 0.8) codes.add("SHOT_UNDER_PRESSURE");
                if (num(e, "chanceQuality") >= 0.2) codes.add("HIGH_QUALITY_CHANCE");
                if (num(e, "secondsSinceRegain") <= 15) codes.add("QUICK_ATTACK_AFTER_REGAIN");
                if (e.containsKey("setPiece")) codes.add("SET_PIECE_CHANCE");
                if (flag(e, "header")) codes.add("HEADER");
                if (flag(e, "deflected")) codes.add("DEFLECTED_FOR_CORNER");
            }
            case SAVE -> codes.add(flag(e, "held") ? "KEEPER_SAVE" : flag(e, "parriedOut") ? "PARRIED_FOR_CORNER" : "REBOUND_CONCEDED");
            case GOAL -> codes.add("GOAL_SCORED");
            case RESTART -> codes.add(String.valueOf(e.get("restart")));
            case FATIGUE -> codes.add("PLAYER_TIRING");
            case SUBSTITUTION -> codes.add("SUBSTITUTION");
            case MOVE -> {
            }
        }
        return List.copyOf(codes);
    }
}
