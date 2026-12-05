package com.netguard.controller;

import com.netguard.exception.BusinessException;
import com.netguard.model.ActionType;
import com.netguard.model.Device;
import com.netguard.service.DeviceService;
import com.netguard.service.ResponseActionService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class ActionController {

    private final ResponseActionService responseActions;
    private final DeviceService devices;

    public ActionController(ResponseActionService responseActions, DeviceService devices) {
        this.responseActions = responseActions;
        this.devices = devices;
    }

    @GetMapping("/actions")
    public String history(@RequestParam(required = false) ActionType actionType, Model model) {
        List<Device> list = devices.list();
        model.addAttribute("actions", responseActions.history(actionType));
        model.addAttribute("devices", list);
        model.addAttribute("isolation", responseActions.isolationStatus(list));
        model.addAttribute("actionType", actionType);
        model.addAttribute("actionTypes", ActionType.values());
        return "actions/history";
    }

    @PostMapping("/actions/isolate")
    public String isolate(@RequestParam Long deviceId, @RequestParam(required = false) Long alertId,
                          @RequestParam String reason, @RequestParam(required = false) String returnTo,
                          Authentication authentication, RedirectAttributes redirect) {
        String target = target(alertId, returnTo);
        try {
            responseActions.requestIsolation(deviceId, alertId, reason, authentication.getName());
            redirect.addFlashAttribute("success", "Solicitud de aislamiento registrada (acción simulada).");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:" + target;
    }

    @PostMapping("/actions/{deviceId}/release")
    public String release(@PathVariable Long deviceId, @RequestParam(required = false) String reason,
                          @RequestParam(required = false) Long alertId,
                          @RequestParam(required = false) String returnTo,
                          Authentication authentication, RedirectAttributes redirect) {
        String target = target(alertId, returnTo);
        try {
            responseActions.release(deviceId, alertId, reason, authentication.getName());
            redirect.addFlashAttribute("success", "Liberación registrada (acción simulada).");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:" + target;
    }

    // Solo rutas internas
    private String target(Long alertId, String returnTo) {
        if ("alert".equals(returnTo) && alertId != null) {
            return "/alerts/" + alertId;
        }
        return "/actions";
    }
}
