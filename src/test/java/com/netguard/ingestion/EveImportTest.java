package com.netguard.ingestion;

import com.netguard.NetguardTest;
import com.netguard.dto.ImportResult;
import com.netguard.exception.BusinessException;
import com.netguard.model.Alert;
import com.netguard.model.EventSource;
import com.netguard.repository.AlertRepository;
import com.netguard.repository.NetworkEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@NetguardTest
class EveImportTest {

    private static final Path SAMPLE = Path.of("samples", "eve", "eve_lab_ejemplo.json");
    private static final Path INVALID = Path.of("samples", "eve", "eve_lineas_invalidas.json");

    @Autowired
    EveImportService importService;
    @Autowired
    NetworkEventRepository events;
    @Autowired
    AlertRepository alerts;
    @Autowired
    MockMvc mvc;

    private MockMultipartFile file(Path path, String name) throws Exception {
        return new MockMultipartFile("file", name, "application/json", Files.readAllBytes(path));
    }

    @Test
    void importsSampleFileStoresEventsAndGeneratesAlerts() throws Exception {
        ImportResult result = importService.importFile(file(SAMPLE, "eve.json"));

        assertThat(result.totalLines()).isEqualTo(42);
        assertThat(result.imported()).isEqualTo(41);
        assertThat(result.ignored()).isEqualTo(1);
        assertThat(result.invalid()).isZero();
        assertThat(result.duplicates()).isZero();

        assertThat(events.count()).isEqualTo(41);
        assertThat(events.countBySource(EventSource.SURICATA)).isEqualTo(41);
        assertThat(events.countBySource(EventSource.SIMULATED)).isZero();

        assertThat(result.alertsGenerated()).isEqualTo(5);
        List<String> codes = alerts.findAll().stream().map(a -> a.getRule().getCode()).sorted().toList();
        assertThat(codes).containsExactly("PORT_SCAN", "REPEATED_CONNECTIONS",
                "SURICATA_ALERT", "SURICATA_ALERT", "SURICATA_ALERT");

        Alert scan = alerts.findAll().stream().filter(a -> a.getRule().getCode().equals("PORT_SCAN")).findFirst().orElseThrow();
        assertThat(scan.getEvent().getSrcIp()).isEqualTo("203.0.113.50");
        assertThat(scan.getEvent().getRawJson()).contains("\"event_type\":\"flow\"");
    }

    @Test
    void reimportingSameFileDoesNotDuplicateRecords() throws Exception {
        importService.importFile(file(SAMPLE, "eve.json"));
        long events1 = events.count();
        long alerts1 = alerts.count();

        ImportResult second = importService.importFile(file(SAMPLE, "eve.json"));

        assertThat(second.imported()).isZero();
        assertThat(second.duplicates()).isEqualTo(41);
        assertThat(second.alertsGenerated()).isZero();
        assertThat(events.count()).isEqualTo(events1);
        assertThat(alerts.count()).isEqualTo(alerts1);
    }

    @Test
    void invalidLinesAreReportedWithoutStoppingTheImport() throws Exception {
        ImportResult result = importService.importFile(file(INVALID, "eve.json"));

        assertThat(result.totalLines()).isEqualTo(5);
        assertThat(result.imported()).isEqualTo(1);
        assertThat(result.invalid()).isEqualTo(4);
        assertThat(result.errors()).hasSize(4);
        assertThat(result.errors().get(0)).startsWith("Línea 2");
    }

    @Test
    void rejectsEmptyWrongTypeAndOversizedFiles() {
        assertThatThrownBy(() -> importService.importFile(new MockMultipartFile("file", "eve.json", "application/json", new byte[0])))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> importService.importFile(new MockMultipartFile("file", "malware.exe", "application/octet-stream", "x".getBytes())))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Tipo de archivo");
        assertThatThrownBy(() -> importService.importFile(new MockMultipartFile("file", "grande.json", "application/json", new byte[10 * 1024 * 1024 + 1])))
                .isInstanceOf(BusinessException.class).hasMessageContaining("tamaño");
        assertThat(events.count()).isZero();
    }

    @Test
    @WithMockUser(username = "analista-test", roles = "ANALYST")
    void uploadThroughWebFormShowsResult() throws Exception {
        mvc.perform(multipart("/import").file(file(SAMPLE, "eve.json")).with(csrf()))
                .andExpect(status().isOk()).andExpect(view().name("import"))
                .andExpect(model().attributeExists("result"));
        assertThat(events.count()).isEqualTo(41);
    }

    @Test
    @WithMockUser(username = "analista-test", roles = "ANALYST")
    void uploadOfDisallowedFileShowsError() throws Exception {
        mvc.perform(multipart("/import").file(new MockMultipartFile("file", "x.exe", "application/octet-stream", "x".getBytes())).with(csrf()))
                .andExpect(status().isOk()).andExpect(model().attributeExists("error"))
                .andExpect(model().attributeDoesNotExist("result"));
    }

    @Test
    void handlesUtf8BomAndRejectsBinaryContent() throws Exception {
        String bomLine = "\uFEFF{\"timestamp\":\"2026-11-20T18:00:00.000000-0500\",\"event_type\":\"flow\",\"src_ip\":\"198.51.100.20\"}";
        MockMultipartFile withBom = new MockMultipartFile("file", "bom.json", "application/json",
                bomLine.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        ImportResult result = importService.importFile(withBom);
        assertThat(result.imported()).isEqualTo(1);
        assertThat(result.invalid()).isZero();

        byte[] binaryPayload = new byte[]{0x7B, 0x00, 0x01, 0x7D};
        MockMultipartFile disguised = new MockMultipartFile("file", "falso.json", "application/json", binaryPayload);
        assertThatThrownBy(() -> importService.importFile(disguised))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("binario");
    }

    @Test
    void importsLabMuestraWithOneDuplicate() throws Exception {
        byte[] data;
        try (var in = getClass().getResourceAsStream("/eve_lab_muestra.json")) {
            data = in.readAllBytes();
        }

        ImportResult result = importService.importFile(
                new MockMultipartFile("file", "eve_lab_muestra.json", "application/json", data));

        assertThat(result.totalLines()).isEqualTo(5);
        assertThat(result.imported()).isEqualTo(4);
        assertThat(result.duplicates()).isEqualTo(1);
        assertThat(result.invalid()).isZero();
        assertThat(result.alertsGenerated()).isEqualTo(2);
        assertThat(events.count()).isEqualTo(4);
    }
}
