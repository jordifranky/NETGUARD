package com.netguard.dto;

import java.util.List;

public record ImportResult(
        String fileName,
        int totalLines,
        int imported,
        int duplicates,
        int ignored,
        int invalid,
        int alertsGenerated,
        List<String> errors) {

    public int rejected() {
        return invalid + ignored;
    }
}
