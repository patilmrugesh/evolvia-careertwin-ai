package com.evolvia.backend.competency.controller;

import com.evolvia.backend.auth.service.AuthenticatedUser;
import com.evolvia.backend.competency.dto.CompetencyDetailResponse;
import com.evolvia.backend.competency.dto.CompetencyEventPageResponse;
import com.evolvia.backend.competency.dto.CompetencyOverviewResponse;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.service.CompetencyQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Thin REST controller for longitudinal student competency profiles,
 * progression trends, and explainable update history.
 */
@RestController
@RequestMapping("/api/v1/competencies")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class CompetencyController {

    private final CompetencyQueryService competencyQueryService;

    @GetMapping("/overview")
    public ResponseEntity<CompetencyOverviewResponse> getOverview(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(competencyQueryService.getOverview(principal.userId()));
    }

    @GetMapping("/skills/{skillId}")
    public ResponseEntity<CompetencyDetailResponse> getSkillProfile(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID skillId) {
        return ResponseEntity.ok(competencyQueryService.getSkillProfile(principal.userId(), skillId));
    }

    @GetMapping("/topics/{topicId}")
    public ResponseEntity<CompetencyDetailResponse> getTopicProfile(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID topicId) {
        return ResponseEntity.ok(competencyQueryService.getTopicProfile(principal.userId(), topicId));
    }

    @GetMapping("/subtopics/{subtopicId}")
    public ResponseEntity<CompetencyDetailResponse> getSubtopicProfile(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID subtopicId) {
        return ResponseEntity.ok(competencyQueryService.getSubtopicProfile(principal.userId(), subtopicId));
    }

    @GetMapping("/events")
    public ResponseEntity<CompetencyEventPageResponse> getEvents(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(required = false) ConceptGranularity granularity,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(competencyQueryService.getEvents(principal.userId(), granularity, page, size));
    }
}
