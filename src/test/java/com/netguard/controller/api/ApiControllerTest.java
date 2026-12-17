package com.netguard.controller.api;

import com.netguard.NetguardTest;
import com.netguard.TestEvents;
import com.netguard.model.Severity;
import com.netguard.service.EventSimulationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@NetguardTest
class ApiControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EventSimulationService simulation;

    @Test
    void unauthenticatedRequestsRedirectToLogin() throws Exception {
        mvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "analista-test", roles = "ANALYST")
    void dashboardEndpointsReturnSummaryAndChartsForAuthenticatedUsers() throws Exception {
        simulation.simulate(TestEvents.alert("203.0.113.50", "API Test Alert", Severity.CRITICAL));

        mvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDevices").value(4))
                .andExpect(jsonPath("$.activeDevices").value(3))
                .andExpect(jsonPath("$.simulatedEvents", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.criticalAlerts", greaterThanOrEqualTo(1)));

        mvc.perform(get("/api/dashboard/events-chart").param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.labels", hasSize(7)))
                .andExpect(jsonPath("$.suricata", hasSize(7)))
                .andExpect(jsonPath("$.simulated", hasSize(7)));

        mvc.perform(get("/api/dashboard/incidents-chart").param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.labels", hasSize(7)))
                .andExpect(jsonPath("$.total", hasSize(7)))
                .andExpect(jsonPath("$.criticalHigh", hasSize(7)));
    }

    @Test
    @WithMockUser(username = "admin-test", roles = "ADMIN")
    void eventsAndAlertsEndpointsSupportFiltersAndRejectInvalidEnumParameters() throws Exception {
        simulation.simulate(TestEvents.alert("203.0.113.50", "SQL Injection Probe", Severity.HIGH));

        mvc.perform(get("/api/events")
                        .param("source", "SIMULATED")
                        .param("srcIp", "203.0.113.50")
                        .param("severity", "HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].source").value("SIMULATED"))
                .andExpect(jsonPath("$[0].srcIp").value("203.0.113.50"))
                .andExpect(jsonPath("$[0].severity").value("HIGH"));

        mvc.perform(get("/api/alerts")
                        .param("status", "NEW")
                        .param("severity", "HIGH")
                        .param("ruleCode", "SURICATA_ALERT")
                        .param("q", "SQL Injection Probe"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].ruleCode").value("SURICATA_ALERT"))
                .andExpect(jsonPath("$[0].status").value("NEW"));

        mvc.perform(get("/api/alerts").param("severity", "NO_VALIDO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Parámetro de consulta no válido."));
    }
}
