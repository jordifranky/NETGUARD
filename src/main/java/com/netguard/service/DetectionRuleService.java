package com.netguard.service;

import com.netguard.dto.RuleForm;
import com.netguard.exception.BusinessException;
import com.netguard.exception.NotFoundException;
import com.netguard.model.DetectionRule;
import com.netguard.repository.DetectionRuleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DetectionRuleService {

    private static final Logger log = LoggerFactory.getLogger(DetectionRuleService.class);

    private final DetectionRuleRepository rules;

    public DetectionRuleService(DetectionRuleRepository rules) {
        this.rules = rules;
    }

    @Transactional(readOnly = true)
    public List<DetectionRule> list() {
        return rules.findAllByOrderByIdAsc();
    }

    @Transactional
    public DetectionRule update(Long id, RuleForm form) {
        DetectionRule rule = rules.findById(id)
                .orElseThrow(() -> new NotFoundException("La regla " + id + " no existe."));
        if (rule.usesThreshold() && (form.getThreshold() == null || form.getWindowSeconds() == null)) {
            throw new BusinessException("La regla " + rule.getName() + " requiere umbral y ventana de tiempo.");
        }
        rule.setEnabled(form.isEnabled());
        rule.setSeverity(form.getSeverity());
        if (rule.usesThreshold()) {
            rule.setThreshold(form.getThreshold());
            rule.setWindowSeconds(form.getWindowSeconds());
        }
        log.info("Regla {} actualizada: habilitada={}, umbral={}, ventana={}s", rule.getCode(),
                rule.isEnabled(), rule.getThreshold(), rule.getWindowSeconds());
        return rules.save(rule);
    }
}
