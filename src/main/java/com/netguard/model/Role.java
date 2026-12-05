package com.netguard.model;

public enum Role {
    ADMIN("Administrador"),
    ANALYST("Analista");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
