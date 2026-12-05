package com.netguard.detection;

import com.netguard.model.DetectionRule;
import com.netguard.model.NetworkEvent;

import java.util.Optional;

public interface RuleEvaluator {

    String ruleCode();

    Optional<DetectionResult> evaluate(NetworkEvent event, DetectionRule rule);
}