package com.netguard.ingestion;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.netguard.dto.NetworkEventInput;
import com.netguard.exception.InvalidEveLineException;
import com.netguard.model.EventSource;
import com.netguard.model.Severity;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EveJsonParserTest {

    private final EveJsonParser parser = new EveJsonParser(new ObjectMapper());

    @Test
    void parsesSuricataAlertLine() {
        String line = "{\"timestamp\":\"2026-11-20T18:00:20.123456-0500\",\"event_type\":\"alert\",\"src_ip\":\"203.0.113.50\","
                + "\"src_port\":50123,\"dest_ip\":\"192.0.2.10\",\"dest_port\":445,\"proto\":\"tcp\","
                + "\"alert\":{\"signature\":\"LAB SMB\",\"severity\":1}}";

        NetworkEventInput event = parser.parse(line).orElseThrow();

        assertThat(event.source()).isEqualTo(EventSource.SURICATA);
        assertThat(event.eventType()).isEqualTo("alert");
        assertThat(event.srcIp()).isEqualTo("203.0.113.50");
        assertThat(event.destPort()).isEqualTo(445);
        assertThat(event.protocol()).isEqualTo("TCP");
        assertThat(event.signature()).isEqualTo("LAB SMB");
        assertThat(event.severity()).isEqualTo(Severity.CRITICAL);
        assertThat(event.eventTime()).isEqualTo(Instant.parse("2026-11-20T23:00:20.123456Z"));
        assertThat(event.fingerprint()).hasSize(64);
        assertThat(event.rawJson()).isEqualTo(line);
    }

    @Test
    void mapsSuricataSeverityScale() {
        assertThat(Severity.fromSuricata(1)).isEqualTo(Severity.CRITICAL);
        assertThat(Severity.fromSuricata(2)).isEqualTo(Severity.HIGH);
        assertThat(Severity.fromSuricata(3)).isEqualTo(Severity.MEDIUM);
        assertThat(Severity.fromSuricata(4)).isEqualTo(Severity.LOW);
    }

    @Test
    void sameLineProducesSameFingerprint() {
        String line = "{\"timestamp\":\"2026-11-20T18:00:00.000000+0000\",\"event_type\":\"flow\",\"src_ip\":\"198.51.100.20\"}";
        assertThat(parser.parse(line).orElseThrow().fingerprint())
                .isEqualTo(parser.parse("  " + line + "  ").orElseThrow().fingerprint());
    }

    @Test
    void ignoresRecordsWithoutSourceIp() {
        String stats = "{\"timestamp\":\"2026-11-20T18:00:00.000000-0500\",\"event_type\":\"stats\"}";
        assertThat(parser.parse(stats)).isEmpty();
    }

    @Test
    void rejectsMalformedInput() {
        assertThatThrownBy(() -> parser.parse("no es json")).isInstanceOf(InvalidEveLineException.class);
        assertThatThrownBy(() -> parser.parse("[1,2]")).isInstanceOf(InvalidEveLineException.class);
        assertThatThrownBy(() -> parser.parse(
                "{\"timestamp\":\"2026-11-20T18:00:00.000000-0500\",\"src_ip\":\"999.1.1.1\"}"))
                .isInstanceOf(InvalidEveLineException.class);
        assertThatThrownBy(() -> parser.parse("{\"timestamp\":\"ayer\",\"src_ip\":\"198.51.100.20\"}"))
                .isInstanceOf(InvalidEveLineException.class);
    }

    @Test
    void validatesIpAddresses() {
        assertThat(IpAddressValidator.isValid("192.0.2.10")).isTrue();
        assertThat(IpAddressValidator.isValid("2001:db8::1")).isTrue();
        assertThat(IpAddressValidator.isValid("256.1.1.1")).isFalse();
        assertThat(IpAddressValidator.isValid("example.com")).isFalse();
        assertThat(IpAddressValidator.isValid("")).isFalse();
    }
}
