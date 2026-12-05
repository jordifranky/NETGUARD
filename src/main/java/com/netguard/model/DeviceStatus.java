package com.netguard.model;

public enum DeviceStatus {
    ACTIVE("Activo"),
    INACTIVE("Inactivo");

    private final String label;

    DeviceStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
