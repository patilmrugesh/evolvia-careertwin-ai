package com.evolvia.backend.diagnostic.controller;

import com.evolvia.backend.assessment.dto.AssessmentAttemptResponse;
import com.evolvia.backend.auth.service.AuthenticatedUser;
import com.evolvia.backend.common.exception.ConflictException;
import com.evolvia.backend.diagnostic.dto.CreateReassessmentPlanRequest;
import com.evolvia.backend.diagnostic.dto.ReassessmentPlanResponse;
import com.evolvia.backend.diagnostic.dto.ReassessmentRecommendationsResponse;
import com.evolvia.backend.diagnostic.service.ReassessmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reassessments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class ReassessmentController {

    private final ReassessmentService reassessmentService;

    @Value("${app.reassessment.enabled:true}")
    private boolean reassessmentEnabled = true;

    @GetMapping("/recommendations")
    public ResponseEntity<ReassessmentRecommendationsResponse> getRecommendations(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(required = false) UUID roleId) {
        return ResponseEntity.ok(reassessmentService.getRecommendations(principal.userId(), roleId));
    }

    @PostMapping("/plans")
    public ResponseEntity<ReassessmentPlanResponse> createPlan(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody CreateReassessmentPlanRequest request) {
        if (!reassessmentEnabled) {
            throw new ConflictException(
                    "REASSESSMENT_DISABLED",
                    "Targeted reassessment is currently disabled by configuration."
            );
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reassessmentService.createPlan(principal.userId(), request));
    }

    @PostMapping("/plans/{planId}/start")
    public ResponseEntity<AssessmentAttemptResponse> startPlan(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID planId) {
        if (!reassessmentEnabled) {
            throw new ConflictException(
                    "REASSESSMENT_DISABLED",
                    "Targeted reassessment is currently disabled by configuration."
            );
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reassessmentService.startPlan(principal.userId(), planId));
    }
}
