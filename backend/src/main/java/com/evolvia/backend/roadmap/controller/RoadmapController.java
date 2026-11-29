package com.evolvia.backend.roadmap.controller;

import com.evolvia.backend.auth.service.AuthenticatedUser;
import com.evolvia.backend.roadmap.dto.GenerateRoadmapRequest;
import com.evolvia.backend.roadmap.dto.LearningPromptResponse;
import com.evolvia.backend.roadmap.dto.RoadmapDetailResponse;
import com.evolvia.backend.roadmap.dto.RoadmapItemResponse;
import com.evolvia.backend.roadmap.dto.RoadmapSummaryResponse;
import com.evolvia.backend.roadmap.dto.UpdateTaskStatusRequest;
import com.evolvia.backend.roadmap.service.RoadmapService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Thin REST controller for personalized learning roadmaps, task progress,
 * deterministic AI tutoring prompts, and roadmap regeneration.
 */
@RestController
@RequestMapping("/api/v1/roadmaps")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class RoadmapController {

    private final RoadmapService roadmapService;

    @PostMapping
    public ResponseEntity<RoadmapDetailResponse> generateRoadmap(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody GenerateRoadmapRequest request) {
        RoadmapService.GenerationOutcome outcome = roadmapService.generateRoadmapWithOutcome(principal.userId(), request);
        HttpStatus status = outcome.createdNew() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(outcome.roadmap());
    }

    @GetMapping
    public ResponseEntity<List<RoadmapSummaryResponse>> listRoadmaps(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(roadmapService.listRoadmaps(principal.userId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoadmapDetailResponse> getRoadmap(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID id) {
        return ResponseEntity.ok(roadmapService.getRoadmap(principal.userId(), id));
    }

    @PatchMapping("/{id}/items/{itemId}")
    public ResponseEntity<RoadmapItemResponse> updateTaskStatus(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID id,
            @PathVariable UUID itemId,
            @Valid @RequestBody UpdateTaskStatusRequest request) {
        return ResponseEntity.ok(roadmapService.updateTaskStatus(principal.userId(), id, itemId, request));
    }

    @GetMapping("/{id}/prompts/{skillId}")
    public ResponseEntity<LearningPromptResponse> getLearningPrompt(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID id,
            @PathVariable UUID skillId) {
        return ResponseEntity.ok(roadmapService.generatePromptForSkill(principal.userId(), id, skillId));
    }

    @PostMapping("/{id}/regenerate")
    public ResponseEntity<RoadmapDetailResponse> regenerateRoadmap(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID id) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roadmapService.regenerateRoadmap(principal.userId(), id));
    }
}

