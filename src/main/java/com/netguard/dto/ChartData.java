package com.netguard.dto;

import java.util.List;

public record ChartData(List<String> labels, List<Long> suricata, List<Long> simulated) {
}