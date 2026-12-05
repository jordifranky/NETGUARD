package com.netguard.dto;

import com.netguard.model.EventSource;

import java.time.Instant;

public record EventTimePoint(EventSource source, Instant eventTime) {
}