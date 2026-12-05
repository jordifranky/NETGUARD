package com.netguard.controller;

import com.netguard.model.EventSource;
import com.netguard.model.NetworkEvent;
import com.netguard.model.Severity;
import com.netguard.service.EventQueryService;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class EventController {

    private static final int PAGE_SIZE = 20;

    private final EventQueryService events;

    public EventController(EventQueryService events) {
        this.events = events;
    }

    @GetMapping("/events")
    public String list(@RequestParam(required = false) EventSource source,
                       @RequestParam(required = false) String srcIp,
                       @RequestParam(required = false) String eventType,
                       @RequestParam(required = false) Severity severity,
                       @RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        Page<NetworkEvent> result = events.search(source, srcIp, eventType, severity, q, Math.max(page, 0), PAGE_SIZE);
        model.addAttribute("page", result);
        model.addAttribute("source", source);
        model.addAttribute("srcIp", srcIp);
        model.addAttribute("eventType", eventType);
        model.addAttribute("severity", severity);
        model.addAttribute("q", q);
        model.addAttribute("sources", EventSource.values());
        model.addAttribute("severities", Severity.values());
        model.addAttribute("eventTypes", events.distinctEventTypes());
        return "events/list";
    }
}
