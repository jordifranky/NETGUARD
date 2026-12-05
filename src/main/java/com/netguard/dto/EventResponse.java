package com.netguard.dto;

import java.time.Instant;

public record EventResponse(
        Long id,
        String source,
        String eventType,
        String srcIp,
        String destIp,
        Integer srcPort,
        Integer destPort,
        String protocol,
        String signature,
        String severity,
        Instant eventTime) {
}