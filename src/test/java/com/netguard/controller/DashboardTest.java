package com.netguard.controller;

import com.netguard.NetguardTest;
import com.netguard.TestEvents;
import com.netguard.dto.ChartData;
import com.netguard.dto.DashboardStats;
import com.netguard.service.DashboardService;
import com.netguard.service.EventSimulationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@NetguardTest
@WithMockUser(username = "admin-test", roles = "ADMIN")
class DashboardTest {

    @Autowired
    DashboardService dashboard;
    @Autowired
    EventSimulationService simulation;
    @Autowired
    MockMvc mvc;

    @Test
    void indicatorsComeFromStoredData() {
        DashboardStats empty = dashboard.stats();
        assertThat(empty.totalDevices()).isEqualTo(4);
        assertThat(empty.activeDevices()).isEqualTo(3);
        assertThat(empty.totalEvents()).isZero();
        assertThat(empty.newAlerts()).isZero();

        simulation.simulate(TestEvents.flow("203.0.113.50", 1, 12, true));
        simulation.simulate(TestEvents.alert("198.51.100.20", "Firma", com.netguard.model.Severity.CRITICAL));

        DashboardStats stats = dashboard.stats();
        assertThat(stats.totalEvents()).isEqualTo(13);
        assertThat(stats.simulatedEvents()).isEqualTo(13);
        assertThat(stats.suricataEvents()).isZero();
        assertThat(stats.totalAlerts()).isEqualTo(2);
        assertThat(stats.newAlerts()).isEqualTo(2);
        assertThat(stats.pendingAlerts()).isEqualTo(2);
        assertThat(stats.criticalAlerts()).isEqualTo(1);
        assertThat(stats.resolvedAlerts()).isZero();
        assertThat(stats.alertsBySeverity()).containsEntry("CRITICAL", 1L).containsEntry("HIGH", 1L);
        assertThat(stats.eventsByType()).containsEntry("flow", 12L).containsEntry("alert", 1L);
        assertThat(dashboard.latestEvents()).hasSize(8);
        assertThat(dashboard.latestAlerts()).hasSize(2);
        assertThat(dashboard.incidentsByPeriod(7).total().stream().mapToLong(Long::longValue).sum()).isEqualTo(2);
    }

    @Test
    void chartCountsEventsPerPeriod() {
        simulation.simulate(TestEvents.flow("203.0.113.50", 1, 5, true));

        ChartData hourly = dashboard.eventsByPeriod(1);
        assertThat(hourly.labels()).hasSize(24);
        assertThat(hourly.simulated().stream().mapToLong(Long::longValue).sum()).isEqualTo(5);
        assertThat(hourly.suricata().stream().mapToLong(Long::longValue).sum()).isZero();

        ChartData daily = dashboard.eventsByPeriod(7);
        assertThat(daily.labels()).hasSize(7);
        assertThat(daily.simulated().stream().mapToLong(Long::longValue).sum()).isEqualTo(5);
    }

    @Test
    void dashboardPageAndApiEndpointsRespond() throws Exception {
        mvc.perform(get("/dashboard")).andExpect(status().isOk()).andExpect(view().name("dashboard"));
        mvc.perform(get("/api/dashboard/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDevices").value(4))
                .andExpect(jsonPath("$.alertsBySeverity.CRITICAL").value(0));
        mvc.perform(get("/api/dashboard/events-chart").param("days", "30")).andExpect(status().isOk())
                .andExpect(jsonPath("$.labels.length()").value(30));
        mvc.perform(get("/api/dashboard/incidents-chart").param("days", "7")).andExpect(status().isOk())
                .andExpect(jsonPath("$.labels.length()").value(7));
        mvc.perform(get("/api/events")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/events").param("source", "INVALIDO")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void simulatorFormProcessesEventsAndListsThem() throws Exception {
        mvc.perform(post("/simulator").with(csrf())
                        .param("srcIp", "203.0.113.50").param("destIp", "192.0.2.10").param("destPort", "22")
                        .param("protocol", "TCP").param("eventType", "alert").param("signature", "Prueba formulario")
                        .param("severity", "HIGH").param("count", "1"))
                .andExpect(status().isOk()).andExpect(view().name("simulator"))
                .andExpect(model().attributeExists("outcome"));

        mvc.perform(get("/events").param("source", "SIMULATED")).andExpect(status().isOk());
        mvc.perform(get("/api/events").param("source", "SIMULATED"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].source").value("SIMULATED"));
        mvc.perform(get("/api/alerts")).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].ruleCode").value("SURICATA_ALERT"));
    }

    @Test
    void simulatorValidatesInput() throws Exception {
        mvc.perform(post("/simulator").with(csrf())
                        .param("srcIp", "no-es-ip").param("destIp", "192.0.2.10").param("destPort", "70000")
                        .param("protocol", "TCP").param("eventType", "flow").param("severity", "LOW").param("count", "500"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("simulatedEventForm", "srcIp", "destPort", "count"))
                .andExpect(model().attributeDoesNotExist("outcome"));
    }
}
