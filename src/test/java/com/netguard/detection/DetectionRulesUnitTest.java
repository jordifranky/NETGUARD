package com.netguard.detection;

import com.netguard.model.DetectionRule;
import com.netguard.model.EventSource;
import com.netguard.model.NetworkEvent;
import com.netguard.model.Severity;
import com.netguard.repository.AlertRepository;
import com.netguard.repository.DetectionRuleRepository;
import com.netguard.repository.NetworkEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DetectionRulesUnitTest {

    @Mock
    private NetworkEventRepository eventRepository;

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private DetectionRuleRepository ruleRepository;

    private static NetworkEvent sampleEvent(String type, Integer destPort) {
        NetworkEvent event = new NetworkEvent();
        event.setSource(EventSource.SIMULATED);
        event.setEventType(type);
        event.setSrcIp("203.0.113.50");
        event.setDestIp("192.0.2.10");
        event.setDestPort(destPort);
        event.setSeverity(Severity.HIGH);
        event.setEventTime(Instant.parse("2026-12-16T07:30:00Z"));
        return event;
    }

    private static DetectionRule sampleRule(String code, boolean enabled, Severity severity,
                                            Integer threshold, Integer windowSeconds) {
        DetectionRule rule = new DetectionRule();
        rule.setCode(code);
        rule.setName(code);
        rule.setDescription("Regla de prueba");
        rule.setEnabled(enabled);
        rule.setSeverity(severity);
        rule.setThreshold(threshold);
        rule.setWindowSeconds(windowSeconds);
        return rule;
    }

    @Test
    void suricataAlertRuleTriggersOnlyForAlertEventsWithFallbackValues() {
        SuricataAlertRule evaluator = new SuricataAlertRule();
        DetectionRule rule = sampleRule(DetectionRule.SURICATA_ALERT, true, Severity.MEDIUM, null, null);

        NetworkEvent alertEvent = sampleEvent("ALERT", 445);
        alertEvent.setDestIp(null);
        alertEvent.setSignature(null);

        Optional<DetectionResult> triggered = evaluator.evaluate(alertEvent, rule);
        assertThat(triggered).isPresent();
        assertThat(triggered.get().severity()).isEqualTo(Severity.HIGH);
        assertThat(triggered.get().description()).contains("sin firma").contains("?");

        assertThat(evaluator.evaluate(sampleEvent("flow", 445), rule)).isEmpty();
    }

    @Test
    void portScanRuleRespectsThresholdNullPortAndDuplicateWindow() {
        PortScanRule evaluator = new PortScanRule(eventRepository, alertRepository);
        DetectionRule rule = sampleRule(DetectionRule.PORT_SCAN, true, Severity.HIGH, 5, 60);
        NetworkEvent event = sampleEvent("flow", 80);
        Instant from = event.getEventTime().minusSeconds(60);

        assertThat(evaluator.evaluate(sampleEvent("flow", null), rule)).isEmpty();
        verifyNoInteractions(eventRepository, alertRepository);

        when(eventRepository.countDistinctDestPorts("203.0.113.50", from, event.getEventTime())).thenReturn(4L);
        assertThat(evaluator.evaluate(event, rule)).isEmpty();

        when(eventRepository.countDistinctDestPorts("203.0.113.50", from, event.getEventTime())).thenReturn(5L);
        when(alertRepository.existsForRuleAndSource(rule, "203.0.113.50", from, event.getEventTime())).thenReturn(true);
        assertThat(evaluator.evaluate(event, rule)).isEmpty();

        when(alertRepository.existsForRuleAndSource(rule, "203.0.113.50", from, event.getEventTime())).thenReturn(false);
        Optional<DetectionResult> triggered = evaluator.evaluate(event, rule);
        assertThat(triggered).isPresent();
        assertThat(triggered.get().severity()).isEqualTo(Severity.HIGH);
        assertThat(triggered.get().description()).contains("5 puertos distintos");
    }

    @Test
    void repeatedConnectionsRuleEvaluatesWindowCountAndExistingAlerts() {
        RepeatedConnectionsRule evaluator = new RepeatedConnectionsRule(eventRepository, alertRepository);
        DetectionRule rule = sampleRule(DetectionRule.REPEATED_CONNECTIONS, true, Severity.MEDIUM, 10, 30);
        NetworkEvent event = sampleEvent("flow", 443);
        Instant from = event.getEventTime().minusSeconds(30);

        when(eventRepository.countBySrcIpAndEventTimeBetween("203.0.113.50", from, event.getEventTime()))
                .thenReturn(9L);
        assertThat(evaluator.evaluate(event, rule)).isEmpty();

        when(eventRepository.countBySrcIpAndEventTimeBetween("203.0.113.50", from, event.getEventTime()))
                .thenReturn(10L);
        when(alertRepository.existsForRuleAndSource(eq(rule), eq("203.0.113.50"), any(), any()))
                .thenReturn(false);

        Optional<DetectionResult> triggered = evaluator.evaluate(event, rule);
        assertThat(triggered).isPresent();
        assertThat(triggered.get().severity()).isEqualTo(Severity.MEDIUM);
        assertThat(triggered.get().description()).contains("10 eventos");
    }

    @Test
    void detectionEngineSkipsDisabledRulesAndRunsEnabledEvaluators() {
        DetectionRule alertRule = sampleRule(DetectionRule.SURICATA_ALERT, true, Severity.MEDIUM, null, null);
        DetectionRule disabledPortScan = sampleRule(DetectionRule.PORT_SCAN, false, Severity.HIGH, 1, 60);
        when(ruleRepository.findAllByOrderByIdAsc()).thenReturn(List.of(alertRule, disabledPortScan));

        DetectionEngine engine = new DetectionEngine(
                List.of(new SuricataAlertRule(), new PortScanRule(eventRepository, alertRepository)),
                ruleRepository
        );

        NetworkEvent event = sampleEvent("alert", 22);
        event.setSignature("Test Signature");

        List<DetectionResult> results = engine.evaluate(event);
        assertThat(results).hasSize(1);
        assertThat(results.get(0).rule().getCode()).isEqualTo(DetectionRule.SURICATA_ALERT);
        verifyNoInteractions(eventRepository);
    }
}
