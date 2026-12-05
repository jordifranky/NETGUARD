package com.netguard.model;

public enum EventSource {
    SURICATA("Suricata"),
    SIMULATED("Simulado");

    private final String label;

    EventSource(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
