package com.netguard.service;

import com.netguard.detection.DetectionEngine;
import com.netguard.detection.DetectionResult;
import com.netguard.dto.NetworkEventInput;
import com.netguard.dto.ProcessingResult;
import com.netguard.mapper.EventMapper;
import com.netguard.model.Alert;
import com.netguard.model.DetectionRule;
import com.netguard.model.NetworkEvent;
import com.netguard.repository.NetworkEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class EventProcessingService {

    private static final Logger log = LoggerFactory.getLogger(EventProcessingService.class);

    private final NetworkEventRepository events;
    private final EventMapper mapper;
    private final DetectionEngine engine;
    private final AlertService alertService;

    public EventProcessingService(NetworkEventRepository events, EventMapper mapper,
                                  DetectionEngine engine, AlertService alertService) {
        this.events = events;
        this.mapper = mapper;
        this.engine = engine;
        this.alertService = alertService;
    }

    @Transactional
    public ProcessingResult process(NetworkEventInput input) {
        return process(input, null);
    }

    @Transactional
    public ProcessingResult process(NetworkEventInput input, Map<String, DetectionRule> enabledRules) {
        if (events.existsByFingerprint(input.fingerprint())) {
            return ProcessingResult.duplicated();
        }
        NetworkEvent event;
        try {
            event = events.save(mapper.toEntity(input));
        } catch (DataIntegrityViolationException ex) {
            log.debug("Evento duplicado detectado por restricción única: {}", input.fingerprint());
            return ProcessingResult.duplicated();
        }
        List<DetectionResult> detections = engine.evaluate(event, enabledRules);
        List<Alert> alerts = detections.stream().map(d -> alertService.createFromDetection(event, d)).toList();
        if (!alerts.isEmpty()) {
            log.info("Evento {} ({}) generó {} alerta(s)", event.getId(), event.getSource(), alerts.size());
        }
        return new ProcessingResult(event, alerts, false);
    }
}
