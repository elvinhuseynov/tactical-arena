package com.tacticalarena.engine.model;

public enum FormationId {
    F_4_3_3("4-3-3"), F_4_4_2("4-4-2"), F_4_2_3_1("4-2-3-1"),
    /** The 4-4-2 diamond (D-092). */
    F_4_1_2_1_2("4-1-2-1-2"),
    F_4_1_4_1("4-1-4-1"), F_3_5_2("3-5-2"), F_3_4_3("3-4-3"), F_5_3_2("5-3-2"), F_5_4_1("5-4-1");

    private final String label;

    FormationId(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static FormationId fromLabel(String label) {
        for (FormationId f : values()) {
            if (f.label.equals(label)) return f;
        }
        throw new IllegalArgumentException("Invalid formation " + label);
    }
}
