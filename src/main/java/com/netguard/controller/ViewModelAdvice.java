package com.netguard.controller;

import com.netguard.model.Alert;
import com.netguard.service.AlertService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice(basePackages = "com.netguard.controller")
public class ViewModelAdvice {

    private final AlertService alertService;

    public ViewModelAdvice(AlertService alertService) {
        this.alertService = alertService;
    }

    @ModelAttribute("currentUser")
    public String currentUser(Authentication authentication) {
        return isLoggedIn(authentication) ? authentication.getName() : null;
    }

    @ModelAttribute("isAdmin")
    public boolean isAdmin(Authentication authentication) {
        return isLoggedIn(authentication) && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }

    @ModelAttribute("path")
    public String path(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ModelAttribute("newAlertsCount")
    public long newAlertsCount(Authentication authentication) {
        return isLoggedIn(authentication) ? alertService.countNew() : 0L;
    }

    @ModelAttribute("notificationAlerts")
    public List<Alert> notificationAlerts(Authentication authentication) {
        return isLoggedIn(authentication) ? alertService.latestNewAlerts() : List.of();
    }

    private boolean isLoggedIn(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
