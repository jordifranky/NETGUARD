package com.netguard.controller.api;

import com.netguard.dto.AlertResponse;
import com.netguard.dto.ChartData;
import com.netguard.dto.DashboardStats;
import com.netguard.dto.EventResponse;
import com.netguard.dto.IncidentChartData;
import com.netguard.mapper.AlertMapper;
import com.netguard.mapper.EventMapper;
import com.netguard.model.AlertStatus;
import com.netguard.model.EventSource;
import com.netguard.model.Severity;
import com.netguard.service.AlertService;
import com.netguard.service.DashboardService;
import com.netguard.service.EventQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final DashboardService dashboard;
    private final EventQueryService events;
    private final AlertService alerts;
    private final EventMapper eventMapper;
    private final AlertMapper alertMapper;

    public ApiController(DashboardService dashboard, EventQueryService events, AlertService alerts,
                         EventMapper eventMapper, AlertMapper alertMapper) {
        this.dashboard = dashboard;
        this.events = events;
        this.alerts = alerts;
        this.eventMapper = eventMapper;
        this.alertMapper = alertMapper;
    }

    @GetMapping("/dashboard/summary")
    public DashboardStats summary() {
        return dashboard.stats();
    }

    @GetMapping("/dashboard/events-chart")
    public ChartData eventsChart(@RequestParam(defaultValue = "7") int days) {
        return dashboard.eventsByPeriod(days);
    }

    @GetMapping("/dashboard/incidents-chart")
    public IncidentChartData incidentsChart(@RequestParam(defaultValue = "7") int days) {
        return dashboard.incidentsByPeriod(days);
    }

    @GetMapping("/events")
    public List<EventResponse> events(@RequestParam(required = false) EventSource source,
                                      @RequestParam(required = false) String srcIp,
                                      @RequestParam(required = false) String eventType,
                                      @RequestParam(required = false) Severity severity,
                                      @RequestParam(required = false) String q,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return events.search(source, srcIp, eventType, severity, q, Math.max(page, 0), Math.min(Math.max(size, 1), 100))
                .map(eventMapper::toResponse).getContent();
    }

    @GetMapping("/alerts")
    public List<AlertResponse> alerts(@RequestParam(required = false) AlertStatus status,
                                      @RequestParam(required = false) Severity severity,
                                      @RequestParam(required = false) String ruleCode,
                                      @RequestParam(required = false) String q,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return alerts.search(status, severity, ruleCode, q, Math.max(page, 0), Math.min(Math.max(size, 1), 100))
                .map(alertMapper::toResponse).getContent();
    }
}
