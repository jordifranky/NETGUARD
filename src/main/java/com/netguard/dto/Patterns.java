package com.netguard.dto;

public final class Patterns {

    public static final String IPV4 =
            "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$";

    public static final String OPTIONAL_MAC = "^$|^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$";

    private Patterns() {
    }
}