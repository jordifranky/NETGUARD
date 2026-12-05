package com.netguard.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Component("fmt")
public class ViewFormatter {

    private static final Logger log = LoggerFactory.getLogger(ViewFormatter.class);
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final ZoneId zone;

    public ViewFormatter(NetguardProperties properties) {
        this.zone = resolveZone(properties.timezone());
    }

    private ZoneId resolveZone(String configured) {
        if (configured == null || configured.isBlank()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(configured.trim());
        } catch (DateTimeException ex) {
            log.warn("Zona horaria '{}' no válida; se usará la zona del sistema ({}).",
                    configured, ZoneId.systemDefault());
            return ZoneId.systemDefault();
        }
    }

    public ZoneId zone() {
        return zone;
    }

    public String dateTime(Instant instant) {
        return instant == null ? "—" : FORMAT.withZone(zone).format(instant);
    }
}
