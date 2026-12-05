package com.netguard.model;

public enum AlertStatus {
    NEW("Nueva"),
    IN_REVIEW("En revisión"),
    RESOLVED("Resuelta"),
    FALSE_POSITIVE("Falso positivo");

    private final String label;

    AlertStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
