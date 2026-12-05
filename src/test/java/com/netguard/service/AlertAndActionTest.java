package com.netguard.service;

import com.netguard.NetguardTest;
import com.netguard.TestEvents;
import com.netguard.exception.BusinessException;
import com.netguard.model.*;
import com.netguard.repository.AlertActionRepository;
import com.netguard.repository.AlertRepository;
import com.netguard.repository.DeviceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@NetguardTest
class AlertAndActionTest {

    @Autowired
    EventSimulationService simulation;
    @Autowired
    AlertService alertService;
    @Autowired
    ResponseActionService responseActions;
    @Autowired
    AlertRepository alerts;
    @Autowired
    AlertActionRepository actions;
    @Autowired
    DeviceRepository devices;
    @Autowired
    MockMvc mvc;

    private Alert newAlert() {
        simulation.simulate(TestEvents.alert("203.0.113.50", "Alerta de prueba", Severity.HIGH));
        return alerts.findAll().get(0);
    }

    @Test
    void updatingAlertStatusPersistsAndRegistersAction() {
        Alert alert = newAlert();

        alertService.updateStatus(alert.getId(), AlertStatus.IN_REVIEW, "admin-test");
        alertService.updateStatus(alert.getId(), AlertStatus.FALSE_POSITIVE, "admin-test");

        assertThat(alerts.findById(alert.getId()).orElseThrow().getStatus()).isEqualTo(AlertStatus.FALSE_POSITIVE);
        List<AlertAction> history = actions.findByAlertIdOrderByCreatedAtDescIdDesc(alert.getId());
        assertThat(history).hasSize(2);
        assertThat(history.get(0).getActionType()).isEqualTo(ActionType.ALERT_STATUS_CHANGE);
        assertThat(history.get(0).getPerformedBy().getUsername()).isEqualTo("admin-test");
        assertThat(history.get(0).getReason()).contains("Falso positivo");
    }

    @Test
    void sameStatusDoesNotRegisterAnAction() {
        Alert alert = newAlert();
        alertService.updateStatus(alert.getId(), AlertStatus.NEW, "admin-test");
        assertThat(actions.count()).isZero();
    }

    @Test
    void isolationLifecycleIsRegisteredAndReversible() {
        Device device = devices.findByIpAddress("192.0.2.10").orElseThrow();
        Alert alert = newAlert();

        assertThat(responseActions.isIsolated(device)).isFalse();
        AlertAction request = responseActions.requestIsolation(device.getId(), alert.getId(), "Escaneo detectado", "admin-test");
        assertThat(request.isSimulated()).isTrue();
        assertThat(request.getActionType()).isEqualTo(ActionType.ISOLATION_REQUEST);
        assertThat(request.getReason()).isEqualTo("Escaneo detectado");
        assertThat(request.getCreatedAt()).isNotNull();
        assertThat(responseActions.isIsolated(device)).isTrue();

        assertThatThrownBy(() -> responseActions.requestIsolation(device.getId(), null, "otra vez", "admin-test"))
                .isInstanceOf(BusinessException.class);

        responseActions.release(device.getId(), "Falsa alarma", "admin-test");
        assertThat(responseActions.isIsolated(device)).isFalse();

        assertThatThrownBy(() -> responseActions.release(device.getId(), null, "admin-test"))
                .isInstanceOf(BusinessException.class);

        List<AlertAction> history = responseActions.history();
        assertThat(history).hasSize(2);
        assertThat(history.get(0).getActionType()).isEqualTo(ActionType.RELEASE);
        assertThat(history.get(1).getActionType()).isEqualTo(ActionType.ISOLATION_REQUEST);
    }

    @Test
    void isolationRequiresReason() {
        Device device = devices.findByIpAddress("192.0.2.10").orElseThrow();
        assertThatThrownBy(() -> responseActions.requestIsolation(device.getId(), null, "  ", "admin-test"))
                .isInstanceOf(BusinessException.class);
        assertThat(actions.count()).isZero();
    }

    @Test
    @WithMockUser(username = "analista-test", roles = "ANALYST")
    void analystUpdatesAlertStatusThroughWeb() throws Exception {
        Alert alert = newAlert();

        mvc.perform(get("/alerts/{id}", alert.getId())).andExpect(status().isOk()).andExpect(view().name("alerts/detail"));
        mvc.perform(post("/alerts/{id}/status", alert.getId()).with(csrf()).param("status", "RESOLVED"))
                .andExpect(redirectedUrl("/alerts/" + alert.getId()));

        assertThat(alerts.findById(alert.getId()).orElseThrow().getStatus()).isEqualTo(AlertStatus.RESOLVED);
        mvc.perform(get("/alerts").param("status", "RESOLVED")).andExpect(status().isOk());
        mvc.perform(get("/alerts/{id}", 987654)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin-test", roles = "ADMIN")
    void adminRequestsAndReleasesIsolationThroughWeb() throws Exception {
        Device device = devices.findByIpAddress("203.0.113.1").orElseThrow();

        mvc.perform(post("/actions/isolate").with(csrf()).param("deviceId", device.getId().toString())
                        .param("reason", "Prueba de laboratorio"))
                .andExpect(redirectedUrl("/actions"));
        assertThat(responseActions.isIsolated(device)).isTrue();
        mvc.perform(get("/actions")).andExpect(status().isOk()).andExpect(view().name("actions/history"));

        mvc.perform(post("/actions/{id}/release", device.getId()).with(csrf())).andExpect(redirectedUrl("/actions"));
        assertThat(responseActions.isIsolated(device)).isFalse();
        assertThat(actions.count()).isEqualTo(2);

        mvc.perform(get("/actions").param("actionType", "RELEASE")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin-test", roles = "ADMIN")
    void isolationAndReleaseFromAlertDetailLinkToAlertHistory() throws Exception {
        Device device = devices.findByIpAddress("192.0.2.10").orElseThrow();
        Alert alert = newAlert();

        mvc.perform(post("/actions/isolate").with(csrf())
                        .param("deviceId", device.getId().toString())
                        .param("alertId", alert.getId().toString())
                        .param("returnTo", "alert")
                        .param("reason", "Contención desde alerta"))
                .andExpect(redirectedUrl("/alerts/" + alert.getId()));

        mvc.perform(post("/actions/{id}/release", device.getId()).with(csrf())
                        .param("alertId", alert.getId().toString())
                        .param("returnTo", "alert")
                        .param("reason", "Verificado"))
                .andExpect(redirectedUrl("/alerts/" + alert.getId()));

        assertThat(actions.findByAlertIdOrderByCreatedAtDescIdDesc(alert.getId())).hasSize(2);
    }
}
