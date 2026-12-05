package com.netguard.ingestion;

import com.netguard.config.NetguardProperties;
import com.netguard.detection.DetectionEngine;
import com.netguard.dto.ImportResult;
import com.netguard.dto.NetworkEventInput;
import com.netguard.dto.ProcessingResult;
import com.netguard.exception.BusinessException;
import com.netguard.exception.InvalidEveLineException;
import com.netguard.model.DetectionRule;
import com.netguard.service.EventProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class EveImportService {

    private static final Logger log = LoggerFactory.getLogger(EveImportService.class);
    private static final int MAX_REPORTED_ERRORS = 15;
    private static final int BINARY_SNIFF_BYTES = 512;
    private static final List<String> ALLOWED_EXTENSIONS = List.of(".json", ".jsonl", ".log");

    private final EveJsonParser parser;
    private final EventProcessingService processingService;
    private final DetectionEngine detectionEngine;
    private final NetguardProperties properties;

    public EveImportService(EveJsonParser parser, EventProcessingService processingService,
                            DetectionEngine detectionEngine, NetguardProperties properties) {
        this.parser = parser;
        this.processingService = processingService;
        this.detectionEngine = detectionEngine;
        this.properties = properties;
    }

    public ImportResult importFile(MultipartFile file) {
        validate(file);
        try (InputStream in = file.getInputStream()) {
            return importStream(in, safeName(file.getOriginalFilename()));
        } catch (IOException ex) {
            throw new BusinessException("No se pudo leer el archivo: " + ex.getMessage());
        }
    }

    public ImportResult importStream(InputStream in, String fileName) throws IOException {
        BufferedInputStream buffered = new BufferedInputStream(in);
        rejectBinaryContent(buffered);

        Map<String, DetectionRule> enabledRules = detectionEngine.loadEnabledRulesMap();
        int total = 0, imported = 0, duplicates = 0, ignored = 0, invalid = 0, alerts = 0;
        List<String> errors = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(buffered, StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 && line.startsWith("\uFEFF")) {
                    line = line.substring(1);
                }
                if (line.isBlank()) {
                    continue;
                }
                if (total >= properties.imports().maxLines()) {
                    throw new BusinessException("El archivo supera el máximo de "
                            + properties.imports().maxLines() + " líneas por importación.");
                }
                total++;
                try {
                    Optional<NetworkEventInput> parsed = parser.parse(line);
                    if (parsed.isEmpty()) {
                        ignored++;
                        continue;
                    }
                    ProcessingResult result = processingService.process(parsed.get(), enabledRules);
                    if (result.duplicate()) {
                        duplicates++;
                    } else {
                        imported++;
                        alerts += result.alerts().size();
                    }
                } catch (InvalidEveLineException ex) {
                    invalid++;
                    if (errors.size() < MAX_REPORTED_ERRORS) {
                        errors.add("Línea " + lineNumber + ": " + ex.getMessage());
                    }
                }
            }
        }
        log.info("Importación EVE '{}': procesados={}, importados={}, duplicados={}, ignorados={}, inválidos={}, alertas={}",
                fileName, total, imported, duplicates, ignored, invalid, alerts);
        return new ImportResult(fileName, total, imported, duplicates, ignored, invalid, alerts, errors);
    }

    private void rejectBinaryContent(BufferedInputStream stream) throws IOException {
        stream.mark(BINARY_SNIFF_BYTES);
        byte[] sample = stream.readNBytes(BINARY_SNIFF_BYTES);
        stream.reset();
        for (byte b : sample) {
            if (b == 0x00) {
                throw new BusinessException("El archivo parece binario y no un archivo de texto EVE JSON válido.");
            }
        }
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Seleccione un archivo EVE JSON para importar.");
        }
        if (file.getSize() > properties.imports().maxSizeBytes()) {
            throw new BusinessException("El archivo supera el tamaño máximo de "
                    + (properties.imports().maxSizeBytes() / (1024 * 1024)) + " MB.");
        }
        String name = safeName(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
        if (ALLOWED_EXTENSIONS.stream().noneMatch(name::endsWith)) {
            throw new BusinessException("Tipo de archivo no permitido. Use " + String.join(", ", ALLOWED_EXTENSIONS) + ".");
        }
    }

    private String safeName(String original) {
        if (original == null || original.isBlank()) {
            return "archivo";
        }
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        return name.length() > 120 ? name.substring(0, 120) : name;
    }
}
