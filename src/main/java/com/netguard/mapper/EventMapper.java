package com.netguard.mapper;

import com.netguard.dto.EventResponse;
import com.netguard.dto.NetworkEventInput;
import com.netguard.model.NetworkEvent;
import org.springframework.stereotype.Component;

import java.time.temporal.ChronoUnit;

@Component
public class EventMapper {

    public NetworkEvent toEntity(NetworkEventInput in) {
        NetworkEvent e = new NetworkEvent();
        e.setSource(in.source());
        e.setEventType(in.eventType());
        e.setSrcIp(in.srcIp());
        e.setDestIp(in.destIp());
        e.setSrcPort(in.srcPort());
        e.setDestPort(in.destPort());
        e.setProtocol(in.protocol());
        e.setSignature(in.signature());
        e.setSeverity(in.severity());
        e.setEventTime(in.eventTime() == null ? null : in.eventTime().truncatedTo(ChronoUnit.MICROS));
        e.setRawJson(in.rawJson());
        e.setFingerprint(in.fingerprint());
        return e;
    }

    public EventResponse toResponse(NetworkEvent e) {
        return new EventResponse(e.getId(), e.getSource().name(), e.getEventType(), e.getSrcIp(), e.getDestIp(),
                e.getSrcPort(), e.getDestPort(), e.getProtocol(), e.getSignature(), e.getSeverity().name(),
                e.getEventTime());
    }
}