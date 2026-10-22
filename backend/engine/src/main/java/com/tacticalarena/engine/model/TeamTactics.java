package com.tacticalarena.engine.model;

/** The five spike controls (D-008). A measurement instrument, not the final strategic ceiling. */
public record TeamTactics(
        BuildUp buildUp,
        DefensivePosture defensivePosture,
        AttackFocus attackFocus,
        DefensiveWidth defensiveWidth,
        AfterRegain afterRegain) {

    public enum BuildUp { SHORT, MIXED, DIRECT }

    public enum DefensivePosture { LOW, MID, HIGH }

    public enum AttackFocus { LEFT, CENTER, RIGHT, BALANCED }

    public enum DefensiveWidth { NARROW, BALANCED, WIDE }

    public enum AfterRegain { COUNTER, SECURE }

    public static TeamTactics defaults() {
        return new TeamTactics(BuildUp.MIXED, DefensivePosture.MID, AttackFocus.BALANCED,
                DefensiveWidth.BALANCED, AfterRegain.SECURE);
    }
}
