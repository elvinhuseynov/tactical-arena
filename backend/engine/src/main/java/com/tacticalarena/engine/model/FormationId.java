package com.tacticalarena.engine.model;

public enum FormationId {
    F_4_3_3("4-3-3"), F_4_4_2("4-4-2"), F_4_2_3_1("4-2-3-1");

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
