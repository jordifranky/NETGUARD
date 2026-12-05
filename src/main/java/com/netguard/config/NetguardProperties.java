package com.netguard.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "netguard")
public record NetguardProperties(
        @DefaultValue Credentials admin,
        @DefaultValue Credentials analyst,
        @DefaultValue ImportSettings imports,
        @DefaultValue("") String timezone) {

    public record Credentials(@DefaultValue("") String username, @DefaultValue("") String password) {
        public boolean isConfigured() {
            return !username.isBlank() && !password.isBlank();
        }
    }

    public record ImportSettings(
            @DefaultValue("10485760") long maxSizeBytes,
            @DefaultValue("50000") int maxLines) {
    }
}
