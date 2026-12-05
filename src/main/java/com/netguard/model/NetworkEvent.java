package com.netguard.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "network_events")
@Getter
@Setter
@NoArgsConstructor
public class NetworkEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventSource source;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    @Column(name = "src_ip", nullable = false, length = 45)
    private String srcIp;

    @Column(name = "dest_ip", length = 45)
    private String destIp;

    @Column(name = "src_port")
    private Integer srcPort;

    @Column(name = "dest_port")
    private Integer destPort;

    @Column(length = 20)
    private String protocol;

    @Column(length = 255)
    private String signature;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Severity severity;

    @Column(name = "event_time", nullable = false)
    private Instant eventTime;

    @Column(name = "raw_json", nullable = false, columnDefinition = "text")
    private String rawJson;

    @Column(nullable = false, unique = true, length = 64)
    private String fingerprint;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
