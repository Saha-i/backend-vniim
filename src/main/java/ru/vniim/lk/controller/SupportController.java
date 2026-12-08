package ru.vniim.lk.controller;

import java.nio.charset.StandardCharsets;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import ru.vniim.lk.dto.SupportCreateRequest;
import ru.vniim.lk.dto.SupportStatusRequest;
import ru.vniim.lk.dto.SupportTicketResponse;
import ru.vniim.lk.entity.User;
import ru.vniim.lk.service.AuthService;
import ru.vniim.lk.service.SupportService;

@RestController
@RequestMapping("/api/support")
public class SupportController {

    private final SupportService supportService;
    private final AuthService authService;

    public SupportController(SupportService supportService, AuthService authService) {
        this.supportService = supportService;
        this.authService = authService;
    }

    @GetMapping
    public List<SupportTicketResponse> list() {
        return supportService.list(authService.currentUser());
    }

    @GetMapping("/{id}")
    public SupportTicketResponse get(@PathVariable Long id) {
        return supportService.get(id, authService.currentUser());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    public SupportTicketResponse create(@Valid @ModelAttribute SupportCreateRequest request,
                                        @RequestParam(value = "files", required = false) MultipartFile[] files) {
        User customer = authService.currentUser();
        return supportService.create(customer, request, files);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('STAFF')")
    public SupportTicketResponse updateStatus(@PathVariable Long id,
                                              @Valid @RequestBody SupportStatusRequest request) {
        return supportService.updateStatus(id, request.status());
    }

    @GetMapping("/{id}/attachments/{index}")
    public ResponseEntity<Resource> attachment(@PathVariable Long id, @PathVariable int index) {
        User user = authService.currentUser();
        SupportService.AttachmentFile file = supportService.attachment(id, index, user);
        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (file.contentType() != null) {
            try {
                mediaType = MediaType.parseMediaType(file.contentType());
            } catch (IllegalArgumentException ignored) {
                // Неизвестный тип отдаём как поток байтов.
            }
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(file.size())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(file.name(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(file.resource());
    }
}
