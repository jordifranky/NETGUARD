package com.netguard.controller;

import com.netguard.dto.SimulatedEventForm;
import com.netguard.dto.SimulationResult;
import com.netguard.exception.BusinessException;
import com.netguard.model.Severity;
import com.netguard.service.EventSimulationService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class SimulatorController {

    private final EventSimulationService simulation;

    public SimulatorController(EventSimulationService simulation) {
        this.simulation = simulation;
    }

    @GetMapping("/simulator")
    public String form(Model model) {
        model.addAttribute("simulatedEventForm", new SimulatedEventForm());
        return view(model);
    }

    @PostMapping("/simulator")
    public String submit(@Valid @ModelAttribute("simulatedEventForm") SimulatedEventForm form,
                         BindingResult result, Model model) {
        if (!result.hasErrors()) {
            try {
                SimulationResult outcome = simulation.simulate(form);
                model.addAttribute("outcome", outcome);
            } catch (BusinessException ex) {
                model.addAttribute("error", ex.getMessage());
            }
        }
        return view(model);
    }

    private String view(Model model) {
        model.addAttribute("severities", Severity.values());
        return "simulator";
    }
}
