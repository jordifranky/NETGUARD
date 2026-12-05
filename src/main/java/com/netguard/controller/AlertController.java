package com.netguard.controller;

import com.netguard.model.Alert;
import com.netguard.model.AlertStatus;
import com.netguard.model.Device;
import com.netguard.model.NetworkEvent;
import com.netguard.model.Severity;
import com.netguard.service.AlertService;
import com.netguard.service.DetectionRuleService;
import com.netguard.service.DeviceService;
import com.netguard.service.ResponseActionService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class AlertController {

    private static final int PAGE_SIZE = 20;

    private final AlertService alerts;
    private final ResponseActionService responseActions;
    private final DeviceService deviceService;
    private final DetectionRuleService ruleService;

    public AlertController(AlertService alerts, ResponseActionService responseActions,
                           DeviceService deviceService, DetectionRuleService ruleService) {
        this.alerts = alerts;
        this.responseActions = responseActions;
        this.deviceService = deviceService;
        this.ruleService = ruleService;
    }

    @GetMapping("/alerts")
    public String list(@RequestParam(required = false) AlertStatus status,
                       @RequestParam(required = false) Severity severity,
                       @RequestParam(required = false) String ruleCode,
                       @RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        Page<Alert> result = alerts.search(status, severity, ruleCode, q, Math.max(page, 0), PAGE_SIZE);
        model.addAttribute("page", result);
        model.addAttribute("status", status);
        model.addAttribute("severity", severity);
        model.addAttribute("ruleCode", ruleCode);
        model.addAttribute("q", q);
        model.addAttribute("rules", ruleService.list());
        model.addAttribute("statuses", AlertStatus.values());
        model.addAttribute("severities", Severity.values());
        return "alerts/list";
    }

    @GetMapping("/alerts/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Alert alert = alerts.get(id);
        NetworkEvent event = alert.getEvent();

        List<String> ips = new ArrayList<>();
        ips.add(event.getSrcIp());
        if (event.getDestIp() != null) {
            ips.add(event.getDestIp());
        }
        List<Device> involved = deviceService.findByIps(ips);
        Map<Long, Boolean> isolation = new LinkedHashMap<>(responseActions.isolationStatus(involved));

        model.addAttribute("alert", alert);
        model.addAttribute("event", event);
        model.addAttribute("involvedDevices", involved);
        model.addAttribute("isolation", isolation);
        model.addAttribute("history", responseActions.historyForAlert(id));
        model.addAttribute("statuses", AlertStatus.values());
        return "alerts/detail";
    }

    @PostMapping("/alerts/{id}/status")
    public String updateStatus(@PathVariable Long id, @RequestParam AlertStatus status,
                               Authentication authentication, RedirectAttributes redirect) {
        alerts.updateStatus(id, status, authentication.getName());
        redirect.addFlashAttribute("success", "Estado actualizado a " + status.getLabel() + ".");
        return "redirect:/alerts/" + id;
    }
}
