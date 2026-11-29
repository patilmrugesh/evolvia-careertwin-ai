package com.evolvia.backend.career.controller;

import com.evolvia.backend.auth.service.AuthenticatedUser;
import com.evolvia.backend.career.dto.RecommendationsResponse;
import com.evolvia.backend.career.service.CareerRecommendationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Thin REST controller for deterministic career recommendations.
 */
@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class CareerRecommendationController {

    private final CareerRecommendationService recommendationService;

    @GetMapping
    public ResponseEntity<RecommendationsResponse> getRecommendations(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(recommendationService.getRecommendations(principal.userId()));
    }
}

