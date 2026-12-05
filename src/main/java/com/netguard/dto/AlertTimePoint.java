package com.netguard.dto;

import com.netguard.model.Severity;

import java.time.Instant;

public record AlertTimePoint(Severity severity, Instant createdAt) {
}
