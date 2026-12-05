package com.netguard.controller;

import com.netguard.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("stats", dashboard.stats());
        model.addAttribute("latestEvents", dashboard.latestEvents());
        model.addAttribute("latestAlerts", dashboard.latestAlerts());
        return "dashboard";
    }
}
