package com.netguard.model;

public enum DeviceType {
    SERVER("Servidor"),
    WORKSTATION("Estación de trabajo"),
    ROUTER("Router"),
    SWITCH("Switch"),
    FIREWALL("Firewall"),
    IOT("Dispositivo IoT"),
    OTHER("Otro");

    private final String label;

    DeviceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
