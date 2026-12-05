package com.netguard.security;

import com.netguard.NetguardTest;
import com.netguard.model.Role;
import com.netguard.model.User;
import com.netguard.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@NetguardTest
class AuthenticationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    UserRepository users;

    @Test
    void protectedPagesRedirectToLogin() throws Exception {
        for (String path : new String[]{"/dashboard", "/devices", "/events", "/alerts", "/import", "/simulator", "/actions"}) {
            mvc.perform(get(path)).andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrlPattern("**/login"));
        }
        mvc.perform(get("/api/dashboard/summary")).andExpect(status().is3xxRedirection());
    }

    @Test
    void loginPageIsPublic() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
    }

    @Test
    void validCredentialsAuthenticateAndGoToDashboard() throws Exception {
        mvc.perform(formLogin("/login").user("admin-test").password("Clave-De-Prueba-123"))
                .andExpect(authenticated().withUsername("admin-test").withRoles("ADMIN"))
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    void invalidCredentialsAreRejected() throws Exception {
        mvc.perform(formLogin("/login").user("admin-test").password("incorrecta"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin("/login").user("no-existe").password("x"))
                .andExpect(unauthenticated());
    }

    @Test
    void passwordsAreStoredWithBCrypt() {
        User admin = users.findByUsername("admin-test").orElseThrow();
        assertThat(admin.getPasswordHash()).startsWith("$2").doesNotContain("Clave-De-Prueba-123");
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(users.findByUsername("analista-test").orElseThrow().getRole()).isEqualTo(Role.ANALYST);
    }

    @Test
    @WithMockUser(username = "admin-test", roles = "ADMIN")
    void logoutRequiresPostAndEndsSession() throws Exception {
        mvc.perform(logout()).andExpect(redirectedUrl("/login?logout")).andExpect(unauthenticated());
    }

    @Test
    @WithMockUser(username = "admin-test", roles = "ADMIN")
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/devices").param("name", "X").param("ipAddress", "10.0.0.1").param("deviceType", "SERVER"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "analista-test", roles = "ANALYST")
    void analystCannotUseAdminOperations() throws Exception {
        mvc.perform(get("/settings")).andExpect(status().isForbidden());
        mvc.perform(get("/devices/new")).andExpect(status().isForbidden());
        mvc.perform(post("/devices").with(csrf()).param("name", "X").param("ipAddress", "10.0.0.1")
                .param("deviceType", "SERVER")).andExpect(status().isForbidden());
        mvc.perform(post("/actions/isolate").with(csrf()).param("deviceId", "1").param("reason", "x"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/dashboard")).andExpect(status().isOk());
    }
}
