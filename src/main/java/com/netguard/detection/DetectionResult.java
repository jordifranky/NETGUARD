package com.netguard.detection;

import com.netguard.model.DetectionRule;
import com.netguard.model.Severity;

public record DetectionResult(DetectionRule rule, String description, Severity severity) {
}