package com.netguard.detection;

import com.netguard.model.DetectionRule;
import com.netguard.model.NetworkEvent;
import com.netguard.repository.DetectionRuleRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class DetectionEngine {

    private final List<RuleEvaluator> evaluators;
    private final DetectionRuleRepository rules;

    public DetectionEngine(List<RuleEvaluator> evaluators, DetectionRuleRepository rules) {
        this.evaluators = evaluators;
        this.rules = rules;
    }

    public List<DetectionResult> evaluate(NetworkEvent event) {
        return evaluate(event, loadEnabledRulesMap());
    }

    // Reglas precargadas
    public List<DetectionResult> evaluate(NetworkEvent event, Map<String, DetectionRule> enabledRules) {
        Map<String, DetectionRule> active = enabledRules != null ? enabledRules : loadEnabledRulesMap();
        List<DetectionResult> results = new ArrayList<>();
        for (RuleEvaluator evaluator : evaluators) {
            DetectionRule rule = active.get(evaluator.ruleCode());
            if (rule != null && rule.isEnabled()) {
                evaluator.evaluate(event, rule).ifPresent(results::add);
            }
        }
        return results;
    }

    public Map<String, DetectionRule> loadEnabledRulesMap() {
        Map<String, DetectionRule> map = new LinkedHashMap<>();
        for (DetectionRule rule : rules.findAllByOrderByIdAsc()) {
            if (rule.isEnabled()) {
                map.put(rule.getCode(), rule);
            }
        }
        return map;
    }
}
