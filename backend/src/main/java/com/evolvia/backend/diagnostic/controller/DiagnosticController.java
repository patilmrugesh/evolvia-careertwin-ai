package com.evolvia.backend.diagnostic.controller;

import com.evolvia.backend.auth.service.AuthenticatedUser;
import com.evolvia.backend.diagnostic.dto.WeaknessOverviewResponse;
import com.evolvia.backend.diagnostic.service.WeaknessDetectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/diagnostics")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class DiagnosticController {

    private final WeaknessDetectionService weaknessDetectionService;

    @GetMapping("/weaknesses")
    public ResponseEntity<WeaknessOverviewResponse> getWeaknesses(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(required = false) UUID roleId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(weaknessDetectionService.analyzeUser(principal.userId(), roleId, page, size));
    }
}
