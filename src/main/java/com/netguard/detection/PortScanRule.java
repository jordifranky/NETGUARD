package com.netguard.detection;

import com.netguard.model.DetectionRule;
import com.netguard.model.NetworkEvent;
import com.netguard.repository.AlertRepository;
import com.netguard.repository.NetworkEventRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
public class PortScanRule implements RuleEvaluator {

    private final NetworkEventRepository events;
    private final AlertRepository alerts;

    public PortScanRule(NetworkEventRepository events, AlertRepository alerts) {
        this.events = events;
        this.alerts = alerts;
    }

    @Override
    public String ruleCode() {
        return DetectionRule.PORT_SCAN;
    }

    @Override
    public Optional<DetectionResult> evaluate(NetworkEvent event, DetectionRule rule) {
        if (event.getDestPort() == null || rule.getThreshold() == null || rule.getWindowSeconds() == null) {
            return Optional.empty();
        }
        Instant to = event.getEventTime();
        Instant from = to.minusSeconds(rule.getWindowSeconds());
        long distinctPorts = events.countDistinctDestPorts(event.getSrcIp(), from, to);
        if (distinctPorts < rule.getThreshold()
                || alerts.existsForRuleAndSource(rule, event.getSrcIp(), from, to)) {
            return Optional.empty();
        }
        String description = "Posible escaneo de puertos: " + event.getSrcIp() + " contactó " + distinctPorts
                + " puertos distintos en " + rule.getWindowSeconds() + " s (umbral " + rule.getThreshold() + ")";
        return Optional.of(new DetectionResult(rule, description, rule.getSeverity()));
    }
}