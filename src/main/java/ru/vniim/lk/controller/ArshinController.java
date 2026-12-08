package ru.vniim.lk.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ru.vniim.lk.dto.ArshinNotFoundResponse;
import ru.vniim.lk.dto.ArshinResponse;
import ru.vniim.lk.service.ArshinService;

@RestController
@RequestMapping("/api")
public class ArshinController {

    private final ArshinService arshinService;

    public ArshinController(ArshinService arshinService) {
        this.arshinService = arshinService;
    }

    @GetMapping("/arshin")
    @PreAuthorize("hasAnyRole('CUSTOMER','STAFF')")
    public ResponseEntity<?> lookup(@RequestParam("number") String number, HttpServletRequest request) {
        ArshinService.LookupResult result = arshinService.lookup(number, clientKey(request));
        if (!result.found()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ArshinNotFoundResponse("NOT_FOUND",
                            "В реестре утверждённых типов нет номера " + number.trim() + ".",
                            result.suggestions()));
        }
        return ResponseEntity.ok(new ArshinResponse("ФГИС «Аршин»", result.item()));
    }

    private String clientKey(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
