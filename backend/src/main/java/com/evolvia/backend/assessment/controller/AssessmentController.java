package com.evolvia.backend.assessment.controller;

import com.evolvia.backend.assessment.dto.AssessmentAttemptResponse;
import com.evolvia.backend.assessment.dto.AssessmentCoverageResponse;
import com.evolvia.backend.assessment.dto.AssessmentHistoryItemResponse;
import com.evolvia.backend.assessment.dto.AssessmentResultResponse;
import com.evolvia.backend.assessment.dto.StartAssessmentRequest;
import com.evolvia.backend.assessment.dto.SubmitAssessmentRequest;
import com.evolvia.backend.assessment.entity.AssessmentScopeType;
import com.evolvia.backend.assessment.service.AssessmentService;
import com.evolvia.backend.auth.service.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

import java.util.List;
import java.util.UUID;

/**
 * Thin REST controller for student technical assessments.
 * All endpoints derive user identity strictly from the verified JWT principal.
 */
@RestController
@RequestMapping("/api/v1/assessments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class AssessmentController {

    private final AssessmentService assessmentService;

    @GetMapping("/coverage")
    public ResponseEntity<AssessmentCoverageResponse> getCoverage(
            @RequestParam(required = false) AssessmentScopeType scopeType,
            @RequestParam(required = false) UUID scopeId) {
        return ResponseEntity.ok(assessmentService.getCoverage(scopeType, scopeId));
    }

    @PostMapping("/start")
    public ResponseEntity<AssessmentAttemptResponse> startAssessment(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody(required = false) StartAssessmentRequest request) {
        AssessmentAttemptResponse response = assessmentService.startAssessment(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<AssessmentHistoryItemResponse>> getHistory(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(assessmentService.getHistory(principal.userId()));
    }

    @GetMapping("/{attemptId}")
    public ResponseEntity<AssessmentAttemptResponse> getAttempt(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID attemptId) {
        return ResponseEntity.ok(assessmentService.getAttempt(principal.userId(), attemptId));
    }

    @PostMapping("/submit")
    public ResponseEntity<AssessmentResultResponse> submitAssessment(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody SubmitAssessmentRequest request) {
        return ResponseEntity.ok(assessmentService.submitAssessment(principal.userId(), request));
    }

    @GetMapping("/{attemptId}/results")
    public ResponseEntity<AssessmentResultResponse> getResults(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID attemptId) {
        return ResponseEntity.ok(assessmentService.getResults(principal.userId(), attemptId));
    }
}

