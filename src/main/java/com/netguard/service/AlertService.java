
package com.netguard.service;

import com.netguard.detection.DetectionResult;
import com.netguard.exception.NotFoundException;
import com.netguard.model.*;
import com.netguard.repository.AlertActionRepository;
import com.netguard.repository.AlertRepository;
import com.netguard.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private final AlertRepository alerts;
    private final AlertActionRepository actions;
    private final UserRepository users;

    public AlertService(AlertRepository alerts, AlertActionRepository actions, UserRepository users) {
        this.alerts = alerts;
        this.actions = actions;
        this.users = users;
    }

    @Transactional
    public Alert createFromDetection(NetworkEvent event, DetectionResult detection) {
        Alert alert = new Alert();
        alert.setEvent(event);
        alert.setRule(detection.rule());
        alert.setDescription(truncate(detection.description(), 500));
        alert.setSeverity(detection.severity());
        alert.setStatus(AlertStatus.NEW);
        return alerts.save(alert);
    }

    @Transactional(readOnly = true)
    public Page<Alert> search(AlertStatus status, Severity severity, int page, int size) {
        return search(status, severity, null, null, page, size);
    }

    @Transactional(readOnly = true)
    public Page<Alert> search(AlertStatus status, Severity severity, String ruleCode,
                              String query, int page, int size) {
        Specification<Alert> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (severity != null) {
                predicates.add(cb.equal(root.get("severity"), severity));
            }
            if (ruleCode != null && !ruleCode.isBlank()) {
                predicates.add(cb.equal(root.get("rule").get("code"), ruleCode.trim()));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("event").get("srcIp")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("event").get("destIp"), "")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return alerts.findAll(spec, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
    }

    @Transactional(readOnly = true)
    public long countPending() {
        return alerts.countByStatusIn(List.of(AlertStatus.NEW, AlertStatus.IN_REVIEW));
    }

    @Transactional(readOnly = true)
    public long countNew() {
        return alerts.countByStatus(AlertStatus.NEW);
    }

    @Transactional(readOnly = true)
    public List<Alert> latestNewAlerts() {
        return alerts.findTop5ByStatusOrderByCreatedAtDescIdDesc(AlertStatus.NEW);
    }

    @Transactional(readOnly = true)
    public Alert get(Long id) {
        return alerts.findById(id).orElseThrow(() -> new NotFoundException("La alerta " + id + " no existe."));
    }

    @Transactional
    public Alert updateStatus(Long id, AlertStatus newStatus, String username) {
        Alert alert = get(id);
        AlertStatus previous = alert.getStatus();
        if (previous == newStatus) {
            return alert;
        }

        alert.setStatus(newStatus);
        alert.setUpdatedAt(Instant.now());
        alerts.save(alert);

        AlertAction action = new AlertAction();
        action.setAlert(alert);
        action.setActionType(ActionType.ALERT_STATUS_CHANGE);
        action.setReason("Estado cambiado de " + previous.getLabel() + " a " + newStatus.getLabel());
        action.setPerformedBy(users.findByUsername(username).orElse(null));
        action.setSimulated(false);
        actions.save(action);

        log.info("Alerta {}: {} -> {} por {}", id, previous, newStatus, username);
        return alert;
    }

    private String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
