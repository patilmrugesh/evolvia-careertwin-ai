package com.evolvia.backend.adaptive.controller;

import com.evolvia.backend.adaptive.dto.AdaptiveRecommendationResponse;
import com.evolvia.backend.adaptive.dto.AdaptiveTutorPromptResponse;
import com.evolvia.backend.adaptive.dto.CreateLearningSessionRequest;
import com.evolvia.backend.adaptive.dto.LearningSessionResponse;
import com.evolvia.backend.adaptive.dto.ResourceFeedbackResponse;
import com.evolvia.backend.adaptive.dto.SubmitResourceFeedbackRequest;
import com.evolvia.backend.adaptive.dto.UpdateLearningSessionRequest;
import com.evolvia.backend.adaptive.service.AdaptiveLearningService;
import com.evolvia.backend.auth.service.AuthenticatedUser;
import com.evolvia.backend.common.exception.ConflictException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class AdaptiveLearningController {

    private final AdaptiveLearningService adaptiveService;

    @Value("${app.adaptive-learning.enabled:true}")
    private boolean adaptiveLearningEnabled = true;

    @GetMapping("/adaptive/recommendations")
    public ResponseEntity<AdaptiveRecommendationResponse> getRecommendations(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(required = false) UUID roleId,
            @RequestParam(required = false) Integer availableMinutes,
            @RequestParam(defaultValue = "false") boolean includeExternal) {
        requireEnabled();
        return ResponseEntity.ok(adaptiveService.getRecommendations(
                principal.userId(), roleId, availableMinutes, includeExternal));
    }

    @GetMapping("/adaptive/skills/{skillId}/resources")
    public ResponseEntity<List<AdaptiveRecommendationResponse.RankedResourceDto>> getSkillResources(
            @PathVariable UUID skillId,
            @RequestParam(defaultValue = "false") boolean includeExternal) {
        requireEnabled();
        return ResponseEntity.ok(adaptiveService.getSkillResources(skillId, includeExternal));
    }

    @PostMapping("/learning-sessions")
    public ResponseEntity<LearningSessionResponse> createSession(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody CreateLearningSessionRequest request) {
        requireEnabled();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adaptiveService.createSession(principal.userId(), request));
    }

    @GetMapping("/learning-sessions")
    public ResponseEntity<Page<LearningSessionResponse>> listSessions(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        requireEnabled();
        return ResponseEntity.ok(adaptiveService.listSessions(principal.userId(), page, size));
    }

    @GetMapping("/learning-sessions/{sessionId}")
    public ResponseEntity<LearningSessionResponse> getSession(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID sessionId) {
        requireEnabled();
        return ResponseEntity.ok(adaptiveService.getSession(principal.userId(), sessionId));
    }

    @PatchMapping("/learning-sessions/{sessionId}")
    public ResponseEntity<LearningSessionResponse> updateSession(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID sessionId,
            @Valid @RequestBody UpdateLearningSessionRequest request) {
        requireEnabled();
        return ResponseEntity.ok(adaptiveService.updateSession(principal.userId(), sessionId, request));
    }

    @PostMapping("/resources/feedback")
    public ResponseEntity<ResourceFeedbackResponse> submitFeedback(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody SubmitResourceFeedbackRequest request) {
        requireEnabled();
        return ResponseEntity.ok(adaptiveService.submitFeedback(principal.userId(), request));
    }

    @GetMapping("/adaptive/sessions/{sessionId}/tutor-prompt")
    public ResponseEntity<AdaptiveTutorPromptResponse> getTutorPrompt(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID sessionId) {
        requireEnabled();
        return ResponseEntity.ok(adaptiveService.generateTutorPrompt(principal.userId(), sessionId));
    }

    private void requireEnabled() {
        if (!adaptiveLearningEnabled) {
            throw new ConflictException(
                    "ADAPTIVE_LEARNING_DISABLED",
                    "Adaptive learning recommendations and sessions are currently disabled by configuration."
            );
        }
    }
}
