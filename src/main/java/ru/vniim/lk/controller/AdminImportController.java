package ru.vniim.lk.controller;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ru.vniim.lk.dto.LegacyImportRequest;
import ru.vniim.lk.dto.LegacyImportResult;
import ru.vniim.lk.service.LegacyImportService;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('STAFF')")
public class AdminImportController {

    private final LegacyImportService legacyImportService;

    public AdminImportController(LegacyImportService legacyImportService) {
        this.legacyImportService = legacyImportService;
    }

    @PostMapping("/legacy-import")
    public LegacyImportResult importLegacy(@Valid @RequestBody LegacyImportRequest request) {
        return legacyImportService.importData(request);
    }
}
