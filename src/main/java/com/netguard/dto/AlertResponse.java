package com.netguard.dto;

import java.time.Instant;

public record AlertResponse(
        Long id,
        Long eventId,
        String ruleCode,
        String description,
        String severity,
        String status,
        Instant createdAt) {
}