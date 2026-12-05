package com.netguard.dto;

import java.util.Map;

public record DashboardStats(
        long totalDevices,
        long activeDevices,
        long totalEvents,
        long suricataEvents,
        long simulatedEvents,
        long totalAlerts,
        long newAlerts,
        long pendingAlerts,
        long criticalAlerts,
        long resolvedAlerts,
        Map<String, Long> alertsBySeverity,
        Map<String, Long> eventsByType) {
}
