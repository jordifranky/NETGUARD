package com.netguard;

import com.netguard.model.Alert;
import com.netguard.model.AlertStatus;
import com.netguard.model.Device;
import com.netguard.repository.AlertActionRepository;
import com.netguard.repository.AlertRepository;
import com.netguard.repository.DeviceRepository;
import com.netguard.repository.NetworkEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@NetguardTest
class EndToEndFlowTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    DeviceRepository devices;
    @Autowired
    NetworkEventRepository events;
    @Autowired
    AlertRepository alerts;
    @Autowired
    AlertActionRepository actions;

    @Test
    void completeMandatoryFunctionalFlow() throws Exception {
        MvcResult loginResult = mvc.perform(formLogin("/login")
                        .user("admin-test")
                        .password("Clave-De-Prueba-123"))
                .andExpect(redirectedUrl("/dashboard"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mvc.perform(post("/devices").session(session).with(csrf())
                        .param("name", "Sensor Laboratorio E2E")
                        .param("ipAddress", "198.51.100.77")
                        .param("macAddress", "00:11:22:33:44:55")
                        .param("deviceType", "WORKSTATION"))
                .andExpect(redirectedUrl("/devices"));
        Device registered = devices.findByIpAddress("198.51.100.77").orElseThrow();
        assertThat(registered.getId()).isNotNull();

        MockMultipartFile eveFile = new MockMultipartFile("file", "eve_lab_ejemplo.json",
                "application/json", Files.readAllBytes(Path.of("samples", "eve", "eve_lab_ejemplo.json")));
        mvc.perform(multipart("/import").file(eveFile).session(session).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("result"));

        assertThat(events.count()).isEqualTo(41);
        mvc.perform(get("/events").session(session)
                        .param("source", "SURICATA")
                        .param("q", "198.51.100.77"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("198.51.100.77")));

        assertThat(alerts.count()).isEqualTo(5);
        Alert repeatedAlert = alerts.findAll().stream()
                .filter(a -> "REPEATED_CONNECTIONS".equals(a.getRule().getCode()))
                .findFirst()
                .orElseThrow();

        mvc.perform(get("/alerts/{id}", repeatedAlert.getId()).session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("alerts/detail"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Sensor Laboratorio E2E")));

        mvc.perform(post("/alerts/{id}/status", repeatedAlert.getId()).session(session).with(csrf())
                        .param("status", "IN_REVIEW"))
                .andExpect(redirectedUrl("/alerts/" + repeatedAlert.getId()));
        assertThat(alerts.findById(repeatedAlert.getId()).orElseThrow().getStatus())
                .isEqualTo(AlertStatus.IN_REVIEW);

        assertThat(actions.count()).isEqualTo(1);
        mvc.perform(get("/actions").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("En revisión")));

        mvc.perform(get("/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard"));
        mvc.perform(get("/api/dashboard/summary").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDevices").value(5))
                .andExpect(jsonPath("$.totalEvents").value(41))
                .andExpect(jsonPath("$.suricataEvents").value(41))
                .andExpect(jsonPath("$.totalAlerts").value(5))
                .andExpect(jsonPath("$.pendingAlerts").value(5));
        mvc.perform(get("/api/dashboard/incidents-chart").session(session).param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.labels.length()").value(7));
    }
}
