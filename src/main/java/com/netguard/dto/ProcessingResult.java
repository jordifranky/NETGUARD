package com.netguard.dto;

import com.netguard.model.Alert;
import com.netguard.model.NetworkEvent;

import java.util.List;

public record ProcessingResult(NetworkEvent event, List<Alert> alerts, boolean duplicate) {

    public static ProcessingResult duplicated() {
        return new ProcessingResult(null, List.of(), true);
    }
}