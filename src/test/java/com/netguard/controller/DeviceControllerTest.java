package com.netguard.controller;

import com.netguard.NetguardTest;
import com.netguard.model.Device;
import com.netguard.model.DeviceStatus;
import com.netguard.repository.DeviceRepository;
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
class DeviceControllerTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    DeviceRepository devices;

    @Test
    void registersDevicePersistsItAndListsIt() throws Exception {
        mvc.perform(post("/devices").with(csrf())
                        .param("name", "Equipo de prueba").param("ipAddress", "10.20.30.40")
                        .param("macAddress", "aa-bb-cc-dd-ee-ff").param("deviceType", "SERVER"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/devices"));

        Device saved = devices.findByIpAddress("10.20.30.40").orElseThrow();
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getMacAddress()).isEqualTo("AA:BB:CC:DD:EE:FF");
        assertThat(saved.getStatus()).isEqualTo(DeviceStatus.ACTIVE);
        assertThat(saved.getRegisteredAt()).isNotNull();

        mvc.perform(get("/devices")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Equipo de prueba")));
    }

    @Test
    void rejectsDuplicateIpAndInvalidData() throws Exception {
        mvc.perform(post("/devices").with(csrf()).param("name", "Otro").param("ipAddress", "192.0.2.10")
                        .param("deviceType", "SERVER"))
                .andExpect(status().isOk()).andExpect(view().name("devices/form"))
                .andExpect(model().attributeHasFieldErrors("deviceForm", "ipAddress"));

        mvc.perform(post("/devices").with(csrf()).param("name", "").param("ipAddress", "300.1.1.1")
                        .param("macAddress", "zz").param("deviceType", "SERVER"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("deviceForm", "name", "ipAddress", "macAddress"));
    }

    @Test
    void editsAndTogglesDevice() throws Exception {
        Device device = devices.findByIpAddress("198.51.100.20").orElseThrow();

        mvc.perform(post("/devices/{id}", device.getId()).with(csrf())
                        .param("name", "Renombrado").param("ipAddress", "198.51.100.20").param("deviceType", "IOT"))
                .andExpect(redirectedUrl("/devices"));
        Device edited = devices.findById(device.getId()).orElseThrow();
        assertThat(edited.getName()).isEqualTo("Renombrado");

        mvc.perform(post("/devices/{id}/toggle", device.getId()).with(csrf()))
                .andExpect(redirectedUrl("/devices"));
        assertThat(devices.findById(device.getId()).orElseThrow().getStatus()).isEqualTo(DeviceStatus.INACTIVE);
        mvc.perform(post("/devices/{id}/toggle", device.getId()).with(csrf()));
        assertThat(devices.findById(device.getId()).orElseThrow().getStatus()).isEqualTo(DeviceStatus.ACTIVE);
    }

    @Test
    void unknownDeviceShowsNotFoundPage() throws Exception {
        mvc.perform(get("/devices/{id}/edit", 999999)).andExpect(status().isNotFound())
                .andExpect(view().name("error/error"));
    }

    @Test
    void filtersDevicesByQueryTypeAndStatus() throws Exception {
        mvc.perform(get("/devices").param("q", "192.0.2.10").param("type", "SERVER").param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("[DEMO] Servidor de laboratorio")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("[DEMO] Router de laboratorio"))));
    }


    @Test
    void rejectsEditingToAnotherDevicesIp() throws Exception {
        Device device = devices.findByIpAddress("198.51.100.20").orElseThrow();

        mvc.perform(post("/devices/{id}", device.getId()).with(csrf())
                        .param("name", "Cambio no permitido").param("ipAddress", "192.0.2.10")
                        .param("deviceType", "SERVER"))
                .andExpect(status().isOk()).andExpect(view().name("devices/form"))
                .andExpect(model().attributeHasFieldErrors("deviceForm", "ipAddress"));

        assertThat(devices.findById(device.getId()).orElseThrow().getIpAddress()).isEqualTo("198.51.100.20");
    }

    @Test
    @WithMockUser(username = "analista-test", roles = "ANALYST")
    void analystCannotEditOrToggleDevices() throws Exception {
        Device device = devices.findByIpAddress("198.51.100.20").orElseThrow();
        String originalName = device.getName();
        DeviceStatus originalStatus = device.getStatus();

        mvc.perform(post("/devices/{id}", device.getId()).with(csrf())
                        .param("name", "Cambio no permitido").param("ipAddress", "198.51.100.20")
                        .param("deviceType", "SERVER"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/devices/{id}/toggle", device.getId()).with(csrf()))
                .andExpect(status().isForbidden());

        Device unchanged = devices.findById(device.getId()).orElseThrow();
        assertThat(unchanged.getName()).isEqualTo(originalName);
        assertThat(unchanged.getStatus()).isEqualTo(originalStatus);
    }
}
