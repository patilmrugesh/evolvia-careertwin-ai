package com.evolvia.backend.taxonomy.controller;

import com.evolvia.backend.auth.service.AuthenticatedUser;
import com.evolvia.backend.taxonomy.dto.CareerTaxonomyResponse;
import com.evolvia.backend.taxonomy.dto.SkillSummaryResponse;
import com.evolvia.backend.taxonomy.dto.SkillTaxonomyResponse;
import com.evolvia.backend.taxonomy.dto.SubtopicDetailResponse;
import com.evolvia.backend.taxonomy.dto.TopicDetailResponse;
import com.evolvia.backend.taxonomy.service.TaxonomyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Thin REST controller exposing the read-only Skill -> Topic -> Subtopic taxonomy
 * and prerequisite DAG endpoints.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class TaxonomyController {

    private final TaxonomyService taxonomyService;

    @GetMapping("/skills")
    public ResponseEntity<List<SkillSummaryResponse>> listSkills(
            @AuthenticationPrincipal AuthenticatedUser principal) {
        return ResponseEntity.ok(taxonomyService.listSkills(principal.userId()));
    }

    @GetMapping("/skills/{skillId}/taxonomy")
    public ResponseEntity<SkillTaxonomyResponse> getSkillTaxonomy(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID skillId) {
        return ResponseEntity.ok(taxonomyService.getSkillTaxonomy(principal.userId(), skillId));
    }

    @GetMapping("/taxonomy/topics/{topicId}")
    public ResponseEntity<TopicDetailResponse> getTopicDetail(@PathVariable UUID topicId) {
        return ResponseEntity.ok(taxonomyService.getTopicDetail(topicId));
    }

    @GetMapping("/taxonomy/subtopics/{subtopicId}")
    public ResponseEntity<SubtopicDetailResponse> getSubtopicDetail(@PathVariable UUID subtopicId) {
        return ResponseEntity.ok(taxonomyService.getSubtopicDetail(subtopicId));
    }

    @GetMapping("/taxonomy/careers/{roleId}")
    public ResponseEntity<CareerTaxonomyResponse> getCareerTaxonomy(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID roleId) {
        return ResponseEntity.ok(taxonomyService.getCareerTaxonomy(principal.userId(), roleId));
    }
}
