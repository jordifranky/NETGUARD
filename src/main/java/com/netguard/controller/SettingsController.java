package com.netguard.controller;

import com.netguard.config.NetguardProperties;
import com.netguard.dto.RuleForm;
import com.netguard.exception.BusinessException;
import com.netguard.model.DetectionRule;
import com.netguard.model.Severity;
import com.netguard.service.DetectionRuleService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SettingsController {

    private final DetectionRuleService rules;
    private final NetguardProperties properties;

    public SettingsController(DetectionRuleService rules, NetguardProperties properties) {
        this.rules = rules;
        this.properties = properties;
    }

    @GetMapping("/settings")
    public String settings(Model model) {
        model.addAttribute("rules", rules.list());
        model.addAttribute("severities", Severity.values());
        model.addAttribute("maxSizeMb", properties.imports().maxSizeBytes() / (1024 * 1024));
        model.addAttribute("maxLines", properties.imports().maxLines());
        return "settings";
    }

    @PostMapping("/settings/rules/{id}")
    public String updateRule(@PathVariable Long id, @Valid @ModelAttribute RuleForm ruleForm,
                             BindingResult result, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("error", result.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:/settings";
        }
        try {
            DetectionRule saved = rules.update(id, ruleForm);
            redirect.addFlashAttribute("success", "Regla \"" + saved.getName() + "\" actualizada.");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/settings";
    }
}
