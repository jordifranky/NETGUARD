package com.netguard.mapper;

import com.netguard.dto.AlertResponse;
import com.netguard.model.Alert;
import org.springframework.stereotype.Component;

@Component
public class AlertMapper {

    public AlertResponse toResponse(Alert a) {
        return new AlertResponse(a.getId(), a.getEvent().getId(), a.getRule().getCode(), a.getDescription(),
                a.getSeverity().name(), a.getStatus().name(), a.getCreatedAt());
    }
}