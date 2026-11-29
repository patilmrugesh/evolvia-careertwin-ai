package com.evolvia.backend.dashboard.controller;

import com.evolvia.backend.auth.service.AuthenticatedUser;
import com.evolvia.backend.dashboard.dto.DashboardResponse;
import com.evolvia.backend.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Thin REST controller for the integrated student dashboard.
 */
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public ResponseEntity<DashboardResponse> getDashboard(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(dashboardService.getDashboard(principal.userId()));
    }
}

