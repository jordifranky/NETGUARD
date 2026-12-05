package com.netguard.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.netguard.dto.NetworkEventInput;
import com.netguard.dto.ProcessingResult;
import com.netguard.dto.SimulatedEventForm;
import com.netguard.dto.SimulationResult;
import com.netguard.exception.BusinessException;
import com.netguard.ingestion.Hashing;
import com.netguard.model.EventSource;
import com.netguard.model.Severity;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class EventSimulationService {

    private final EventProcessingService processingService;
    private final ObjectMapper mapper;

    public EventSimulationService(EventProcessingService processingService, ObjectMapper mapper) {
        this.processingService = processingService;
        this.mapper = mapper;
    }

    public SimulationResult simulate(SimulatedEventForm form) {
        int created = 0;
        int alerts = 0;
        int count = form.getCount() == null ? 1 : form.getCount();
        for (int i = 0; i < count; i++) {
            Integer destPort = form.getDestPort();
            if (form.isIncrementDestPort() && destPort != null) {
                destPort = destPort + i;
                if (destPort > 65535) {
                    throw new BusinessException("El puerto de destino excede 65535 al incrementar. "
                            + "Reduzca la cantidad o el puerto inicial.");
                }
            }
            ProcessingResult result = processingService.process(toInput(form, destPort));
            if (!result.duplicate()) {
                created++;
                alerts += result.alerts().size();
            }
        }
        return new SimulationResult(created, alerts);
    }

    private NetworkEventInput toInput(SimulatedEventForm form, Integer destPort) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        String signature = blankToNull(form.getSignature());
        boolean isAlert = "alert".equals(form.getEventType());
        if (isAlert && signature == null) {
            signature = "Alerta simulada desde NETGUARD";
        }
        Severity severity = form.getSeverity();

        ObjectNode raw = mapper.createObjectNode();
        raw.put("timestamp", now.toString());
        raw.put("event_type", form.getEventType());
        raw.put("src_ip", form.getSrcIp());
        raw.put("dest_ip", form.getDestIp());
        if (form.getSrcPort() != null) {
            raw.put("src_port", form.getSrcPort());
        }
        if (destPort != null) {
            raw.put("dest_port", destPort);
        }
        raw.put("proto", form.getProtocol());
        if (isAlert) {
            ObjectNode alert = raw.putObject("alert");
            alert.put("signature", signature);
            alert.put("severity", severity.name());
        }
        raw.put("netguard_simulated", true);
        raw.put("netguard_id", UUID.randomUUID().toString());
        String rawJson;
        try {
            rawJson = mapper.writeValueAsString(raw);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("No se pudo serializar el evento simulado", ex);
        }
        return new NetworkEventInput(EventSource.SIMULATED, form.getEventType(), form.getSrcIp(), form.getDestIp(),
                form.getSrcPort(), destPort, form.getProtocol(), isAlert ? signature : null, severity, now,
                rawJson, Hashing.sha256(rawJson));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
