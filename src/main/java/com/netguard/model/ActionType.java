package com.netguard.model;

public enum ActionType {
    ISOLATION_REQUEST("Solicitud de aislamiento"),
    RELEASE("Liberación del dispositivo"),
    ALERT_STATUS_CHANGE("Cambio de estado de alerta");

    private final String label;

    ActionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
