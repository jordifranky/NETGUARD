package com.netguard.detection;

import com.netguard.model.DetectionRule;
import com.netguard.model.NetworkEvent;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class SuricataAlertRule implements RuleEvaluator {

    @Override
    public String ruleCode() {
        return DetectionRule.SURICATA_ALERT;
    }

    @Override
    public Optional<DetectionResult> evaluate(NetworkEvent event, DetectionRule rule) {
        if (!"alert".equalsIgnoreCase(event.getEventType())) {
            return Optional.empty();
        }
        String signature = event.getSignature() == null ? "sin firma" : event.getSignature();
        String description = "Alerta recibida: " + signature + " (" + event.getSrcIp() + " → "
                + (event.getDestIp() == null ? "?" : event.getDestIp()) + ")";
        return Optional.of(new DetectionResult(rule, description, event.getSeverity()));
    }
}