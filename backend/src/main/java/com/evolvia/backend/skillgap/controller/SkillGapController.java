package com.evolvia.backend.skillgap.controller;

import com.evolvia.backend.auth.service.AuthenticatedUser;
import com.evolvia.backend.skillgap.dto.SkillGapAnalysisResponse;
import com.evolvia.backend.skillgap.service.SkillGapService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Thin REST controller for per-role skill-gap analysis.
 */
@RestController
@RequestMapping("/api/v1/skill-gaps")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class SkillGapController {

    private final SkillGapService skillGapService;

    @GetMapping("/{roleId}")
    public ResponseEntity<SkillGapAnalysisResponse> getSkillGaps(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID roleId) {
        return ResponseEntity.ok(skillGapService.analyzeRoleSkillGaps(principal.userId(), roleId));
    }
}

