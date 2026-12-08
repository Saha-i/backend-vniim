package ru.vniim.lk.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import ru.vniim.lk.entity.User;
import ru.vniim.lk.service.AuthService;
import ru.vniim.lk.service.ProfileService;

@RestController
@RequestMapping("/api/profile")
@PreAuthorize("hasRole('CUSTOMER')")
public class ProfileController {

    private final ProfileService profileService;
    private final AuthService authService;

    public ProfileController(ProfileService profileService, AuthService authService) {
        this.profileService = profileService;
        this.authService = authService;
    }

    @PostMapping(value = "/power-of-attorney", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void uploadPowerOfAttorney(@RequestParam("file") MultipartFile file) {
        User user = authService.currentUser();
        profileService.savePowerFile(user, file);
    }

    @GetMapping("/power-of-attorney")
    public ResponseEntity<Resource> downloadPowerOfAttorney() {
        User user = authService.currentUser();
        ProfileService.PowerFile file = profileService.powerFile(user);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(file.size())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(file.name(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(file.resource());
    }
}
