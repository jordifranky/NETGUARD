package com.netguard.persistence;

import com.netguard.TestEvents;
import com.netguard.model.Alert;
import com.netguard.model.Severity;
import com.netguard.repository.AlertRepository;
import com.netguard.repository.NetworkEventRepository;
import com.netguard.service.EventSimulationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

// Requiere NETGUARD_TEST_PG_URL definida
@SpringBootTest(properties = {
        "spring.datasource.url=${NETGUARD_TEST_PG_URL}",
        "spring.datasource.driver-class-name=org.postgresql.Driver",
        "spring.datasource.username=${NETGUARD_TEST_PG_USER:netguard}",
        "spring.datasource.password=${NETGUARD_TEST_PG_PASSWORD:}"
})
@ActiveProfiles("test")
@Transactional
@EnabledIfEnvironmentVariable(named = "NETGUARD_TEST_PG_URL", matches = "jdbc:postgresql:.+")
class PostgresPersistenceIT {

    @Autowired
    EventSimulationService simulation;
    @Autowired
    NetworkEventRepository events;
    @Autowired
    AlertRepository alerts;

    @Test
    void eventAndAlertArePersistedInPostgres() {
        long eventsBefore = events.count();
        long alertsBefore = alerts.count();

        simulation.simulate(TestEvents.alert("203.0.113.50", "Prueba PostgreSQL", Severity.HIGH));

        assertThat(events.count()).isEqualTo(eventsBefore + 1);
        assertThat(alerts.count()).isEqualTo(alertsBefore + 1);
        Alert alert = alerts.findTop8ByOrderByCreatedAtDescIdDesc().get(0);
        assertThat(alert.getEvent().getRawJson()).contains("Prueba PostgreSQL");
    }
}
