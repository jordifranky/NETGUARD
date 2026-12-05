package com.netguard.dto;

import java.util.List;

public record IncidentChartData(List<String> labels, List<Long> total, List<Long> criticalHigh) {
}
