package com.netguard.model;

public enum Severity {
    LOW("Baja"),
    MEDIUM("Media"),
    HIGH("Alta"),
    CRITICAL("Crítica");

    private final String label;

    Severity(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    // Escala Suricata
    public static Severity fromSuricata(Integer suricataSeverity) {
        if (suricataSeverity == null) {
            return MEDIUM;
        }
        return switch (suricataSeverity) {
            case 1 -> CRITICAL;
            case 2 -> HIGH;
            case 3 -> MEDIUM;
            default -> LOW;
        };
    }
}
