package com.netguard.controller;

import com.netguard.dto.ImportResult;
import com.netguard.exception.BusinessException;
import com.netguard.ingestion.EveImportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
public class ImportController {

    private final EveImportService importService;

    public ImportController(EveImportService importService) {
        this.importService = importService;
    }

    @GetMapping("/import")
    public String form() {
        return "import";
    }

    @PostMapping("/import")
    public String upload(@RequestParam("file") MultipartFile file, Model model) {
        try {
            ImportResult result = importService.importFile(file);
            model.addAttribute("result", result);
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
        }
        return "import";
    }
}
