package com.netguard.controller;

import com.netguard.dto.DeviceForm;
import com.netguard.exception.BusinessException;
import com.netguard.model.Device;
import com.netguard.model.DeviceStatus;
import com.netguard.model.DeviceType;
import com.netguard.service.DeviceService;
import com.netguard.service.ResponseActionService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class DeviceController {

    private final DeviceService devices;
    private final ResponseActionService responseActions;

    public DeviceController(DeviceService devices, ResponseActionService responseActions) {
        this.devices = devices;
        this.responseActions = responseActions;
    }

    @GetMapping("/devices")
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) DeviceType type,
                       @RequestParam(required = false) DeviceStatus status,
                       Model model) {
        List<Device> list = devices.search(q, type, status);
        model.addAttribute("devices", list);
        model.addAttribute("isolation", responseActions.isolationStatus(list));
        model.addAttribute("q", q);
        model.addAttribute("type", type);
        model.addAttribute("status", status);
        model.addAttribute("types", DeviceType.values());
        model.addAttribute("statuses", DeviceStatus.values());
        return "devices/list";
    }

    @GetMapping("/devices/new")
    public String newForm(Model model) {
        model.addAttribute("deviceForm", new DeviceForm());
        return formView(model, null);
    }

    @PostMapping("/devices")
    public String create(@Valid @ModelAttribute("deviceForm") DeviceForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                Device saved = devices.create(form);
                redirect.addFlashAttribute("success", "Dispositivo " + saved.getName() + " registrado.");
                return "redirect:/devices";
            } catch (BusinessException ex) {
                result.rejectValue("ipAddress", "duplicate", ex.getMessage());
            }
        }
        return formView(model, null);
    }

    @GetMapping("/devices/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("deviceForm", devices.toForm(devices.get(id)));
        return formView(model, id);
    }

    @PostMapping("/devices/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("deviceForm") DeviceForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                Device saved = devices.update(id, form);
                redirect.addFlashAttribute("success", "Dispositivo " + saved.getName() + " actualizado.");
                return "redirect:/devices";
            } catch (BusinessException ex) {
                result.rejectValue("ipAddress", "duplicate", ex.getMessage());
            }
        }
        return formView(model, id);
    }

    @PostMapping("/devices/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes redirect) {
        Device device = devices.toggleStatus(id);
        redirect.addFlashAttribute("success", "Dispositivo " + device.getName() + ": "
                + device.getStatus().getLabel().toLowerCase() + ".");
        return "redirect:/devices";
    }

    private String formView(Model model, Long id) {
        model.addAttribute("deviceId", id);
        model.addAttribute("types", DeviceType.values());
        return "devices/form";
    }
}
