package com.netguard.ingestion;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.netguard.dto.NetworkEventInput;
import com.netguard.exception.InvalidEveLineException;
import com.netguard.model.EventSource;
import com.netguard.model.Severity;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.Optional;

@Component
public class EveJsonParser {

    // Offset Suricata (+0000)
    private static final DateTimeFormatter SURICATA_TIMESTAMP = new DateTimeFormatterBuilder()
            .append(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            .appendOffset("+HHMM", "Z")
            .toFormatter();

    private final ObjectMapper mapper;

    public EveJsonParser(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public Optional<NetworkEventInput> parse(String line) {
        String raw = line.trim();
        JsonNode root;
        try {
            root = mapper.readTree(raw);
        } catch (JsonProcessingException ex) {
            throw new InvalidEveLineException("JSON mal formado", ex);
        }
        if (root == null || !root.isObject()) {
            throw new InvalidEveLineException("La línea no es un objeto JSON");
        }

        String srcIp = text(root, "src_ip");
        String timestamp = text(root, "timestamp");
        if (srcIp == null || timestamp == null) {
            return Optional.empty();
        }
        if (!IpAddressValidator.isValid(srcIp)) {
            throw new InvalidEveLineException("IP de origen inválida: " + abbreviate(srcIp, 50));
        }
        String destIp = text(root, "dest_ip");
        if (destIp != null && !IpAddressValidator.isValid(destIp)) {
            throw new InvalidEveLineException("IP de destino inválida: " + abbreviate(destIp, 50));
        }

        String eventType = abbreviate(text(root, "event_type") == null ? "unknown" : text(root, "event_type"), 40);
        String protocol = text(root, "proto");
        JsonNode alert = root.path("alert");

        String signature = null;
        Severity severity = Severity.LOW;
        if ("alert".equalsIgnoreCase(eventType) && alert.isObject()) {
            signature = abbreviate(text(alert, "signature"), 255);
            Integer sev = alert.path("severity").canConvertToInt() ? alert.path("severity").asInt() : null;
            severity = Severity.fromSuricata(sev);
        }

        return Optional.of(new NetworkEventInput(
                EventSource.SURICATA,
                eventType,
                srcIp,
                destIp,
                port(root, "src_port"),
                port(root, "dest_port"),
                protocol == null ? null : abbreviate(protocol.toUpperCase(), 20),
                signature,
                severity,
                parseTimestamp(timestamp),
                raw,
                Hashing.sha256(raw)));
    }

    private Instant parseTimestamp(String value) {
        try {
            return OffsetDateTime.parse(value, SURICATA_TIMESTAMP).toInstant();
        } catch (DateTimeParseException first) {
            try {
                return OffsetDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant();
            } catch (DateTimeParseException second) {
                throw new InvalidEveLineException("Marca de tiempo inválida: " + abbreviate(value, 40));
            }
        }
    }

    private Integer port(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull() || !value.canConvertToInt()) {
            return null;
        }
        int port = value.asInt();
        return port >= 0 && port <= 65535 ? port : null;
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull() || !value.isValueNode()) {
            return null;
        }
        String text = value.asText().trim();
        return text.isEmpty() ? null : text;
    }

    private String abbreviate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
    }
}