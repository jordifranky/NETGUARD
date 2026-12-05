package com.netguard.detection;

import com.netguard.model.DetectionRule;
import com.netguard.model.NetworkEvent;
import com.netguard.repository.AlertRepository;
import com.netguard.repository.NetworkEventRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
public class RepeatedConnectionsRule implements RuleEvaluator {

    private final NetworkEventRepository events;
    private final AlertRepository alerts;

    public RepeatedConnectionsRule(NetworkEventRepository events, AlertRepository alerts) {
        this.events = events;
        this.alerts = alerts;
    }

    @Override
    public String ruleCode() {
        return DetectionRule.REPEATED_CONNECTIONS;
    }

    @Override
    public Optional<DetectionResult> evaluate(NetworkEvent event, DetectionRule rule) {
        if (rule.getThreshold() == null || rule.getWindowSeconds() == null) {
            return Optional.empty();
        }
        Instant to = event.getEventTime();
        Instant from = to.minusSeconds(rule.getWindowSeconds());
        long count = events.countBySrcIpAndEventTimeBetween(event.getSrcIp(), from, to);
        if (count < rule.getThreshold() || alerts.existsForRuleAndSource(rule, event.getSrcIp(), from, to)) {
            return Optional.empty();
        }
        String description = "Conexiones repetitivas: " + event.getSrcIp() + " generó " + count + " eventos en "
                + rule.getWindowSeconds() + " s (umbral " + rule.getThreshold() + ")";
        return Optional.of(new DetectionResult(rule, description, rule.getSeverity()));
    }
}