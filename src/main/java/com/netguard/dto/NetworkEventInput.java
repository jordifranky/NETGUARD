package com.netguard.dto;

import com.netguard.model.EventSource;
import com.netguard.model.Severity;

import java.time.Instant;

public record NetworkEventInput(
        EventSource source,
        String eventType,
        String srcIp,
        String destIp,
        Integer srcPort,
        Integer destPort,
        String protocol,
        String signature,
        Severity severity,
        Instant eventTime,
        String rawJson,
        String fingerprint) {
}