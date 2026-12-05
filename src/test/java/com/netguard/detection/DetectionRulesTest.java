package com.netguard.detection;

import com.netguard.NetguardTest;
import com.netguard.TestEvents;
import com.netguard.dto.NetworkEventInput;
import com.netguard.dto.ProcessingResult;
import com.netguard.dto.RuleForm;
import com.netguard.ingestion.EveJsonParser;
import com.netguard.model.*;
import com.netguard.repository.AlertRepository;
import com.netguard.repository.DetectionRuleRepository;
import com.netguard.repository.NetworkEventRepository;
import com.netguard.service.DetectionRuleService;
import com.netguard.service.EventProcessingService;
import com.netguard.service.EventSimulationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@NetguardTest
class DetectionRulesTest {

    @Autowired
    EventSimulationService simulation;
    @Autowired
    EventProcessingService processing;
    @Autowired
    EveJsonParser parser;
    @Autowired
    AlertRepository alerts;
    @Autowired
    NetworkEventRepository events;
    @Autowired
    DetectionRuleRepository rules;
    @Autowired
    DetectionRuleService ruleService;

    private List<Alert> alertsOf(String code) {
        return alerts.findAll().stream().filter(a -> a.getRule().getCode().equals(code)).toList();
    }

    @Test
    void simulatedAlertEventTriggersSuricataAlertRule() {
        var outcome = simulation.simulate(TestEvents.alert("203.0.113.50", "Firma de laboratorio", Severity.HIGH));

        assertThat(outcome.eventsCreated()).isEqualTo(1);
        assertThat(outcome.alertsGenerated()).isEqualTo(1);
        Alert alert = alertsOf(DetectionRule.SURICATA_ALERT).get(0);
        assertThat(alert.getSeverity()).isEqualTo(Severity.HIGH);
        assertThat(alert.getStatus()).isEqualTo(AlertStatus.NEW);
        assertThat(alert.getDescription()).contains("Firma de laboratorio");
        assertThat(alert.getEvent().getSource()).isEqualTo(EventSource.SIMULATED);
    }

    @Test
    void realSuricataAlertLineTriggersTheSameRule() {
        String line = "{\"timestamp\":\"2026-11-20T18:00:20.123456-0500\",\"event_type\":\"alert\",\"src_ip\":\"203.0.113.50\","
                + "\"dest_ip\":\"192.0.2.10\",\"dest_port\":445,\"proto\":\"TCP\",\"alert\":{\"signature\":\"LAB SMB\",\"severity\":2}}";
        NetworkEventInput input = parser.parse(line).orElseThrow();

        ProcessingResult result = processing.process(input);

        assertThat(result.alerts()).hasSize(1);
        assertThat(result.alerts().get(0).getRule().getCode()).isEqualTo(DetectionRule.SURICATA_ALERT);
        assertThat(result.alerts().get(0).getSeverity()).isEqualTo(Severity.HIGH);
        assertThat(result.event().getSource()).isEqualTo(EventSource.SURICATA);
        assertThat(processing.process(input).duplicate()).isTrue();
        assertThat(alerts.count()).isEqualTo(1);
    }

    @Test
    void portScanRuleFiresOnceWhenThresholdOfDistinctPortsIsReached() {
        simulation.simulate(TestEvents.flow("203.0.113.50", 1, 9, true));
        assertThat(alertsOf(DetectionRule.PORT_SCAN)).isEmpty();

        simulation.simulate(TestEvents.flow("203.0.113.50", 10, 5, true));

        assertThat(alertsOf(DetectionRule.PORT_SCAN)).hasSize(1);
        assertThat(alertsOf(DetectionRule.PORT_SCAN).get(0).getDescription()).contains("203.0.113.50");
        assertThat(alertsOf(DetectionRule.REPEATED_CONNECTIONS)).isEmpty();
    }

    @Test
    void repeatedConnectionsRuleFiresOnSamePortFlood() {
        simulation.simulate(TestEvents.flow("198.51.100.77", 443, 19, false));
        assertThat(alerts.count()).isZero();

        simulation.simulate(TestEvents.flow("198.51.100.77", 443, 6, false));

        assertThat(alertsOf(DetectionRule.REPEATED_CONNECTIONS)).hasSize(1);
        assertThat(alertsOf(DetectionRule.PORT_SCAN)).isEmpty();
    }

    @Test
    void differentSourcesAreCountedSeparately() {
        simulation.simulate(TestEvents.flow("203.0.113.50", 1, 6, true));
        simulation.simulate(TestEvents.flow("203.0.113.51", 1, 6, true));
        assertThat(alerts.count()).isZero();
    }

    @Test
    void thresholdsAreConfigurable() {
        DetectionRule scan = rules.findByCode(DetectionRule.PORT_SCAN).orElseThrow();
        RuleForm form = new RuleForm();
        form.setEnabled(true);
        form.setSeverity(Severity.CRITICAL);
        form.setThreshold(3);
        form.setWindowSeconds(30);
        ruleService.update(scan.getId(), form);

        simulation.simulate(TestEvents.flow("203.0.113.50", 1, 3, true));

        List<Alert> result = alertsOf(DetectionRule.PORT_SCAN);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSeverity()).isEqualTo(Severity.CRITICAL);
    }

    @Test
    void disabledRuleDoesNotGenerateAlerts() {
        DetectionRule rule = rules.findByCode(DetectionRule.SURICATA_ALERT).orElseThrow();
        RuleForm form = new RuleForm();
        form.setEnabled(false);
        form.setSeverity(rule.getSeverity());
        ruleService.update(rule.getId(), form);

        var outcome = simulation.simulate(TestEvents.alert("203.0.113.50", "x", Severity.HIGH));

        assertThat(outcome.eventsCreated()).isEqualTo(1);
        assertThat(outcome.alertsGenerated()).isZero();
        assertThat(events.count()).isEqualTo(1);
    }

    @Test
    void alertsAreLinkedToTheirEventAndRule() {
        simulation.simulate(TestEvents.alert("203.0.113.50", "enlace", Severity.LOW));
        Alert alert = alerts.findAll().get(0);
        assertThat(alert.getId()).isNotNull();
        assertThat(alert.getEvent().getId()).isNotNull();
        assertThat(alert.getRule().getCode()).isEqualTo(DetectionRule.SURICATA_ALERT);
        assertThat(alert.getCreatedAt()).isNotNull();
        assertThat(alerts.findByEventIdOrderByIdAsc(alert.getEvent().getId())).hasSize(1);
    }
}
