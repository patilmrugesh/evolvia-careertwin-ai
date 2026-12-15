package com.evolvia.backend.diagnostic.service;

import com.evolvia.backend.assessment.dto.AssessmentAttemptResponse;
import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.assessment.entity.Question;
import com.evolvia.backend.assessment.entity.QuestionReviewStatus;
import com.evolvia.backend.assessment.repository.QuestionRepository;
import com.evolvia.backend.assessment.service.AssessmentService;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.SkillRepository;
import com.evolvia.backend.common.exception.ConflictException;
import com.evolvia.backend.common.exception.ResourceNotFoundException;
import com.evolvia.backend.competency.config.CompetencyProperties;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.entity.StudentCompetencyProfile;
import com.evolvia.backend.competency.repository.QuestionInvalidationRepository;
import com.evolvia.backend.competency.repository.StudentCompetencyProfileRepository;
import com.evolvia.backend.diagnostic.dto.CreateReassessmentPlanRequest;
import com.evolvia.backend.diagnostic.dto.ReassessmentPlanResponse;
import com.evolvia.backend.diagnostic.dto.ReassessmentRecommendationsResponse;
import com.evolvia.backend.diagnostic.dto.ReassessmentTargetDto;
import com.evolvia.backend.diagnostic.dto.ReassessmentTargetRequest;
import com.evolvia.backend.diagnostic.dto.WeaknessItemDto;
import com.evolvia.backend.diagnostic.dto.WeaknessOverviewResponse;
import com.evolvia.backend.diagnostic.entity.FreshnessStatus;
import com.evolvia.backend.diagnostic.entity.ReassessmentPlan;
import com.evolvia.backend.diagnostic.entity.ReassessmentPlanStatus;
import com.evolvia.backend.diagnostic.entity.ReassessmentPlanTarget;
import com.evolvia.backend.diagnostic.repository.ReassessmentPlanRepository;
import com.evolvia.backend.diagnostic.repository.ReassessmentPlanTargetRepository;
import com.evolvia.backend.profile.repository.StudentProfileRepository;
import com.evolvia.backend.taxonomy.entity.ConceptPrerequisite;
import com.evolvia.backend.taxonomy.entity.ConceptType;
import com.evolvia.backend.taxonomy.entity.PrerequisiteStrength;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.taxonomy.repository.ConceptPrerequisiteRepository;
import com.evolvia.backend.taxonomy.repository.SkillSubtopicRepository;
import com.evolvia.backend.taxonomy.repository.SkillTopicRepository;
import com.evolvia.backend.user.entity.User;
import com.evolvia.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Deterministic targeted reassessment planning and execution engine ({@code REASSESSMENT_V1}).
 */
@Service
@RequiredArgsConstructor
public class ReassessmentService {

    public static final String ALGORITHM_VERSION = "REASSESSMENT_V1";
    private static final int DEFAULT_QUESTION_COUNT = 10;
    private static final int MAX_QUESTION_COUNT = 15;
    private static final int MAX_TARGETS = 5;

    private final WeaknessDetectionService weaknessDetectionService;
    private final ReassessmentPlanRepository planRepository;
    private final ReassessmentPlanTargetRepository targetRepository;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CareerRoleRepository careerRoleRepository;
    private final SkillRepository skillRepository;
    private final SkillTopicRepository skillTopicRepository;
    private final SkillSubtopicRepository skillSubtopicRepository;
    private final ConceptPrerequisiteRepository prerequisiteRepository;
    private final QuestionRepository questionRepository;
    private final QuestionInvalidationRepository invalidationRepository;
    private final StudentCompetencyProfileRepository profileRepository;
    private final CompetencyProperties competencyProperties;
    private final AssessmentService assessmentService;

    private record ResolvedTarget(
            ConceptGranularity granularity,
            UUID conceptId,
            String conceptName,
            Skill skill,
            SkillTopic topic,
            SkillSubtopic subtopic,
            UUID parentSkillId,
            UUID parentTopicId,
            BigDecimal priorityScore,
            String reasonCode,
            Map<String, Object> reasonParams,
            BigDecimal beforeProficiency,
            EvidenceStatus beforeStatus
    ) {}

    @Transactional(readOnly = true)
    public ReassessmentRecommendationsResponse getRecommendations(UUID userId, UUID roleId) {
        WeaknessOverviewResponse overview = weaknessDetectionService.analyzeUser(userId, roleId, 0, 20);
        Map<UUID, Integer> encountersByGroup = loadEncounterCounts(userId);
        List<Question> published = loadValidPublishedQuestions();

        List<ReassessmentPlanResponse> recommendations = new ArrayList<>();

        // Plan 1: Top Priority Weaknesses (non-overlapping, max 3)
        List<WeaknessItemDto> weakCandidates = overview.weaknesses().stream()
                .filter(w -> w.freshnessStatus() != FreshnessStatus.BLOCKED_NO_FRESH_QUESTIONS)
                .toList();
        if (!weakCandidates.isEmpty()) {
            recommendations.add(buildPreview(
                    "REMEDIATION_PLAN",
                    overview.roleId(),
                    overview.roleName(),
                    pickNonOverlapping(weakCandidates, 3),
                    published,
                    encountersByGroup
            ));
        }

        // Plan 2: Diagnostic Gap Closure (INSUFFICIENT_EVIDENCE / UNASSESSED, max 3)
        List<WeaknessItemDto> diagCandidates = overview.diagnosticNeeds().stream()
                .filter(d -> d.freshnessStatus() != FreshnessStatus.BLOCKED_NO_FRESH_QUESTIONS)
                .toList();
        if (!diagCandidates.isEmpty()) {
            recommendations.add(buildPreview(
                    "DIAGNOSTIC_PLAN",
                    overview.roleId(),
                    overview.roleName(),
                    pickNonOverlapping(diagCandidates, 3),
                    published,
                    encountersByGroup
            ));
        }

        return new ReassessmentRecommendationsResponse(
                ALGORITHM_VERSION,
                overview.roleId(),
                overview.roleName(),
                recommendations
        );
    }

    @Transactional
    public ReassessmentPlanResponse createPlan(UUID userId, CreateReassessmentPlanRequest request) {
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));

        CareerRole role = request.roleId() != null
                ? careerRoleRepository.findById(request.roleId())
                .orElseThrow(() -> new ResourceNotFoundException("ROLE_NOT_FOUND", "Career role not found"))
                : null;

        int requestedCount = request.questionCount() != null
                ? Math.min(MAX_QUESTION_COUNT, Math.max(1, request.questionCount()))
                : DEFAULT_QUESTION_COUNT;

        WeaknessOverviewResponse overview = weaknessDetectionService.analyzeUser(userId, request.roleId(), 0, 50);
        Map<String, WeaknessItemDto> diagByKey = new HashMap<>();
        for (WeaknessItemDto w : overview.weaknesses()) {
            diagByKey.put(w.granularity().name() + ":" + w.conceptId(), w);
        }
        for (WeaknessItemDto d : overview.diagnosticNeeds()) {
            diagByKey.put(d.granularity().name() + ":" + d.conceptId(), d);
        }

        List<ResolvedTarget> resolved = resolveAndConsolidateTargets(userId, request.targets(), diagByKey);
        if (resolved.isEmpty() || resolved.size() > MAX_TARGETS) {
            throw new IllegalArgumentException("Between 1 and 5 distinct targets are required");
        }
        resolved = orderPrerequisiteFirst(resolved);

        Map<UUID, Integer> encountersByGroup = loadEncounterCounts(userId);
        List<Question> published = loadValidPublishedQuestions();
        AllocationResult alloc = allocateQuestions(resolved, published, encountersByGroup, requestedCount);

        if (alloc.selectedQuestions().isEmpty()) {
            throw new ConflictException(
                    "INSUFFICIENT_FRESH_QUESTIONS",
                    "No fresh non-saturated questions remain for the selected target concepts."
            );
        }

        ReassessmentPlan plan = planRepository.save(ReassessmentPlan.builder()
                .id(UUID.randomUUID())
                .user(user)
                .role(role)
                .status(ReassessmentPlanStatus.PROPOSED)
                .algorithmVersion(ALGORITHM_VERSION)
                .freshnessStatus(alloc.overallFreshness())
                .freshnessSummary(alloc.summary())
                .requestedQuestionCount(requestedCount)
                .createdAt(Instant.now())
                .build());

        List<ReassessmentPlanTarget> savedTargets = new ArrayList<>(resolved.size());
        for (int i = 0; i < resolved.size(); i++) {
            ResolvedTarget t = resolved.get(i);
            int count = alloc.allocatedByConceptKey().getOrDefault(t.granularity().name() + ":" + t.conceptId(), 0);
            savedTargets.add(ReassessmentPlanTarget.builder()
                    .id(UUID.randomUUID())
                    .plan(plan)
                    .granularity(t.granularity())
                    .skill(t.skill())
                    .topic(t.topic())
                    .subtopic(t.subtopic())
                    .targetOrder(i + 1)
                    .priorityScore(t.priorityScore())
                    .reasonCode(t.reasonCode())
                    .reasonParams(t.reasonParams())
                    .allocatedQuestionCount(count)
                    .beforeProficiency(t.beforeProficiency())
                    .beforeEvidenceStatus(t.beforeStatus())
                    .build());
        }
        targetRepository.saveAll(savedTargets);

        return toPlanResponse(plan, savedTargets, alloc.perTargetFreshness(), alloc.selectedQuestions().size());
    }

    @Transactional
    public AssessmentAttemptResponse startPlan(UUID userId, UUID planId) {
        if (!studentProfileRepository.existsById(userId)) {
            throw new ConflictException("PROFILE_REQUIRED", "Complete your student profile before starting an assessment");
        }

        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));
        ReassessmentPlan plan = planRepository.findByIdAndUserIdForUpdate(planId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("PLAN_NOT_FOUND", "Reassessment plan not found"));

        if (plan.getStatus() != ReassessmentPlanStatus.PROPOSED) {
            throw new ConflictException("PLAN_ALREADY_STARTED", "This reassessment plan has already been started or completed");
        }

        List<ReassessmentPlanTarget> targets = targetRepository.findByPlanIdOrderByTargetOrderAsc(planId);
        List<ResolvedTarget> resolved = targets.stream()
                .map(t -> new ResolvedTarget(
                        t.getGranularity(),
                        t.conceptId(),
                        t.conceptName(),
                        t.getSkill(),
                        t.getTopic(),
                        t.getSubtopic(),
                        t.getSkill() != null ? t.getSkill().getId()
                                : (t.getTopic() != null ? t.getTopic().getSkill().getId() : t.getSubtopic().getSkill().getId()),
                        t.getTopic() != null ? t.getTopic().getId()
                                : (t.getSubtopic() != null ? t.getSubtopic().getTopic().getId() : null),
                        t.getPriorityScore(),
                        t.getReasonCode(),
                        t.getReasonParams(),
                        t.getBeforeProficiency(),
                        t.getBeforeEvidenceStatus()
                ))
                .toList();

        // Revalidate fresh question availability at start time
        Map<UUID, Integer> encountersByGroup = loadEncounterCounts(userId);
        List<Question> published = loadValidPublishedQuestions();
        AllocationResult alloc = allocateQuestions(resolved, published, encountersByGroup, plan.getRequestedQuestionCount());

        if (alloc.selectedQuestions().isEmpty()) {
            throw new ConflictException(
                    "INSUFFICIENT_FRESH_QUESTIONS",
                    "No fresh non-saturated questions remain for this reassessment plan."
            );
        }

        for (ReassessmentPlanTarget t : targets) {
            int count = alloc.allocatedByConceptKey().getOrDefault(t.getGranularity().name() + ":" + t.conceptId(), 0);
            t.updateAllocatedQuestionCount(count);
        }
        targetRepository.saveAll(targets);

        plan.markStarted(Instant.now(), alloc.overallFreshness(), alloc.summary());
        planRepository.save(plan);

        String notice = alloc.overallFreshness() == FreshnessStatus.LIMITED_FRESH_QUESTIONS
                ? "Limited fresh non-saturated questions are available (" + alloc.selectedQuestions().size() + " selected)."
                : null;

        return assessmentService.startTargetedAttempt(
                user,
                plan,
                alloc.selectedQuestions(),
                alloc.totalEligibleAvailable(),
                notice
        );
    }

    private record AllocationResult(
            List<Question> selectedQuestions,
            int totalEligibleAvailable,
            FreshnessStatus overallFreshness,
            Map<String, Object> summary,
            Map<String, Integer> allocatedByConceptKey,
            Map<String, FreshnessStatus> perTargetFreshness
    ) {}

    private AllocationResult allocateQuestions(
            List<ResolvedTarget> targets,
            List<Question> published,
            Map<UUID, Integer> encountersByGroup,
            int requestedCount) {
        Map<String, List<Question>> eligibleByTarget = new LinkedHashMap<>();
        Map<String, FreshnessStatus> perTargetFreshness = new LinkedHashMap<>();
        Set<UUID> unionEligibleGroups = new HashSet<>();

        for (ResolvedTarget t : targets) {
            String key = t.granularity().name() + ":" + t.conceptId();
            List<Question> raw = published.stream()
                    .filter(q -> matchesTarget(q, t))
                    .toList();

            // Exclude SATURATED (k >= 4) questions from evidence-producing targeted reassessments
            List<Question> nonSaturated = new ArrayList<>();
            Set<UUID> targetGroups = new HashSet<>();
            for (Question q : raw) {
                UUID gid = q.getQuestionGroupId() != null ? q.getQuestionGroupId() : q.getId();
                if (!targetGroups.add(gid)) {
                    continue;
                }
                int k = encountersByGroup.getOrDefault(gid, 0);
                if (k <= 3) {
                    nonSaturated.add(q);
                    unionEligibleGroups.add(gid);
                }
            }

            BigDecimal prof = t.beforeProficiency();
            nonSaturated.sort(Comparator
                    .comparingInt((Question q) -> encountersByGroup.getOrDefault(q.getQuestionGroupId() != null ? q.getQuestionGroupId() : q.getId(), 0))
                    .thenComparingInt(q -> difficultyPreferenceRank(q.getDifficulty(), prof))
                    .thenComparing(Question::getId));

            eligibleByTarget.put(key, nonSaturated);
            int minForTarget = switch (t.granularity()) {
                case SKILL -> 3;
                case TOPIC -> 2;
                case SUBTOPIC -> 1;
            };
            FreshnessStatus fs = nonSaturated.isEmpty()
                    ? FreshnessStatus.BLOCKED_NO_FRESH_QUESTIONS
                    : (nonSaturated.size() < minForTarget ? FreshnessStatus.LIMITED_FRESH_QUESTIONS : FreshnessStatus.READY);
            perTargetFreshness.put(key, fs);
        }

        // Round-robin allocation across targets to honor requestedCount (<= 15) without duplicate questionGroupId
        List<Question> selected = new ArrayList<>();
        Set<UUID> usedGroups = new HashSet<>();
        Map<String, Integer> allocatedCounts = new HashMap<>();
        for (ResolvedTarget t : targets) {
            allocatedCounts.put(t.granularity().name() + ":" + t.conceptId(), 0);
        }

        boolean progress = true;
        while (selected.size() < requestedCount && progress) {
            progress = false;
            for (ResolvedTarget t : targets) {
                if (selected.size() >= requestedCount) {
                    break;
                }
                String key = t.granularity().name() + ":" + t.conceptId();
                for (Question q : eligibleByTarget.getOrDefault(key, List.of())) {
                    UUID gid = q.getQuestionGroupId() != null ? q.getQuestionGroupId() : q.getId();
                    if (usedGroups.add(gid)) {
                        selected.add(q);
                        allocatedCounts.merge(key, 1, Integer::sum);
                        progress = true;
                        break;
                    }
                }
            }
        }

        FreshnessStatus overall;
        if (selected.isEmpty()) {
            overall = FreshnessStatus.BLOCKED_NO_FRESH_QUESTIONS;
        } else if (selected.size() < requestedCount || perTargetFreshness.values().stream().anyMatch(f -> f != FreshnessStatus.READY)) {
            overall = FreshnessStatus.LIMITED_FRESH_QUESTIONS;
        } else {
            overall = FreshnessStatus.READY;
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("requestedQuestions", requestedCount);
        summary.put("selectedQuestions", selected.size());
        summary.put("eligibleFreshGroups", unionEligibleGroups.size());

        return new AllocationResult(selected, unionEligibleGroups.size(), overall, summary, allocatedCounts, perTargetFreshness);
    }

    private List<ResolvedTarget> resolveAndConsolidateTargets(
            UUID userId,
            List<ReassessmentTargetRequest> rawTargets,
            Map<String, WeaknessItemDto> diagByKey) {
        String version = competencyProperties.getAlgorithmVersion();
        Map<String, StudentCompetencyProfile> profileByKey = new HashMap<>();
        for (StudentCompetencyProfile p : profileRepository.findByUserIdAndAlgorithmVersionAndIsActiveTrue(userId, version)) {
            profileByKey.put(p.getGranularity().name() + ":" + p.conceptId(), p);
        }

        Map<String, ResolvedTarget> byKey = new LinkedHashMap<>();
        for (ReassessmentTargetRequest req : rawTargets) {
            String key = req.granularity().name() + ":" + req.conceptId();
            if (byKey.containsKey(key)) {
                continue;
            }
            WeaknessItemDto diag = diagByKey.get(key);
            StudentCompetencyProfile prof = profileByKey.get(key);
            BigDecimal beforeProf = prof != null ? prof.getProficiencyScore() : null;
            EvidenceStatus beforeStatus = prof != null ? prof.getEvidenceStatus() : EvidenceStatus.UNKNOWN;
            BigDecimal priority = diag != null ? diag.priorityScore() : BigDecimal.ZERO;
            String reasonCode = diag != null ? diag.diagnosticCategory().name() : "MANUAL_TARGET";
            Map<String, Object> reasonParams = Map.of("explanation", diag != null ? diag.explanation() : "Student-selected target");

            switch (req.granularity()) {
                case SKILL -> {
                    Skill s = skillRepository.findById(req.conceptId())
                            .orElseThrow(() -> new ResourceNotFoundException("SKILL_NOT_FOUND", "Skill not found"));
                    byKey.put(key, new ResolvedTarget(ConceptGranularity.SKILL, s.getId(), s.getName(),
                            s, null, null, s.getId(), null, priority, reasonCode, reasonParams, beforeProf, beforeStatus));
                }
                case TOPIC -> {
                    SkillTopic t = skillTopicRepository.findWithSkillByIdAndActiveTrue(req.conceptId())
                            .orElseThrow(() -> new ResourceNotFoundException("TOPIC_NOT_FOUND", "Topic not found"));
                    byKey.put(key, new ResolvedTarget(ConceptGranularity.TOPIC, t.getId(), t.getName(),
                            null, t, null, t.getSkill().getId(), t.getId(), priority, reasonCode, reasonParams, beforeProf, beforeStatus));
                }
                case SUBTOPIC -> {
                    SkillSubtopic st = skillSubtopicRepository.findWithSkillAndTopicByIdAndActiveTrue(req.conceptId())
                            .orElseThrow(() -> new ResourceNotFoundException("SUBTOPIC_NOT_FOUND", "Subtopic not found"));
                    byKey.put(key, new ResolvedTarget(ConceptGranularity.SUBTOPIC, st.getId(), st.getName(),
                            null, null, st, st.getSkill().getId(), st.getTopic().getId(), priority, reasonCode, reasonParams, beforeProf, beforeStatus));
                }
            }
        }

        // Consolidate overlapping parent targets if a more specific child target is also selected
        Set<UUID> coveredParentSkills = new HashSet<>();
        Set<UUID> coveredParentTopics = new HashSet<>();
        for (ResolvedTarget rt : byKey.values()) {
            if (rt.granularity() == ConceptGranularity.TOPIC) {
                coveredParentSkills.add(rt.parentSkillId());
            } else if (rt.granularity() == ConceptGranularity.SUBTOPIC) {
                coveredParentSkills.add(rt.parentSkillId());
                coveredParentTopics.add(rt.parentTopicId());
            }
        }

        List<ResolvedTarget> consolidated = new ArrayList<>();
        for (ResolvedTarget rt : byKey.values()) {
            if (rt.granularity() == ConceptGranularity.SKILL && coveredParentSkills.contains(rt.conceptId())) {
                continue;
            }
            if (rt.granularity() == ConceptGranularity.TOPIC && coveredParentTopics.contains(rt.conceptId())) {
                continue;
            }
            consolidated.add(rt);
        }
        return consolidated;
    }

    private List<ResolvedTarget> orderPrerequisiteFirst(List<ResolvedTarget> targets) {
        if (targets.size() <= 1) {
            return targets;
        }
        List<ConceptPrerequisite> prereqs = prerequisiteRepository.findAllWithConcepts();
        Map<String, Set<String>> prereqKeysByTarget = new HashMap<>();
        for (ConceptPrerequisite cp : prereqs) {
            if (cp.getStrength() != PrerequisiteStrength.REQUIRED) {
                continue;
            }
            String pKey = conceptKey(cp.getPrerequisiteType(), cp.getPrerequisiteSkill(), cp.getPrerequisiteTopic(), cp.getPrerequisiteSubtopic());
            String tKey = conceptKey(cp.getTargetType(), cp.getTargetSkill(), cp.getTargetTopic(), cp.getTargetSubtopic());
            if (pKey != null && tKey != null) {
                prereqKeysByTarget.computeIfAbsent(tKey, ignored -> new HashSet<>()).add(pKey);
            }
        }

        // Deterministic topological sort with priority tie-break
        List<ResolvedTarget> remaining = new ArrayList<>(targets);
        remaining.sort(Comparator.comparing(ResolvedTarget::priorityScore, Comparator.reverseOrder())
                .thenComparing(ResolvedTarget::conceptId));
        Set<String> presentKeys = new HashSet<>();
        for (ResolvedTarget t : remaining) {
            presentKeys.add(t.granularity().name() + ":" + t.conceptId());
        }

        List<ResolvedTarget> ordered = new ArrayList<>(remaining.size());
        Set<String> emitted = new HashSet<>();
        while (!remaining.isEmpty()) {
            ResolvedTarget pick = null;
            for (ResolvedTarget candidate : remaining) {
                String cKey = candidate.granularity().name() + ":" + candidate.conceptId();
                Set<String> deps = prereqKeysByTarget.getOrDefault(cKey, Set.of());
                boolean hasUnemittedDep = false;
                for (String dep : deps) {
                    if (presentKeys.contains(dep) && !emitted.contains(dep)) {
                        hasUnemittedDep = true;
                        break;
                    }
                }
                if (!hasUnemittedDep) {
                    pick = candidate;
                    break;
                }
            }
            if (pick == null) {
                pick = remaining.get(0);
            }
            ordered.add(pick);
            emitted.add(pick.granularity().name() + ":" + pick.conceptId());
            remaining.remove(pick);
        }
        return ordered;
    }

    private ReassessmentPlanResponse buildPreview(
            String label,
            UUID roleId,
            String roleName,
            List<WeaknessItemDto> items,
            List<Question> published,
            Map<UUID, Integer> encountersByGroup) {
        List<ResolvedTarget> resolved = items.stream()
                .map(i -> new ResolvedTarget(
                        i.granularity(), i.conceptId(), i.conceptName(),
                        null, null, null, i.parentSkillId(), null,
                        i.priorityScore(), i.diagnosticCategory().name(),
                        Map.of("explanation", i.explanation(), "recommendedAction", i.recommendedAction().name()),
                        i.proficiencyScore(), i.evidenceStatus()))
                .toList();
        AllocationResult alloc = allocateQuestions(resolved, published, encountersByGroup, Math.min(10, Math.max(3, resolved.size() * 3)));
        List<ReassessmentTargetDto> targetDtos = new ArrayList<>();
        for (int idx = 0; idx < resolved.size(); idx++) {
            ResolvedTarget t = resolved.get(idx);
            String key = t.granularity().name() + ":" + t.conceptId();
            targetDtos.add(new ReassessmentTargetDto(
                    t.conceptId(),
                    t.conceptName(),
                    t.granularity(),
                    idx + 1,
                    t.priorityScore(),
                    t.reasonCode(),
                    t.reasonParams(),
                    alloc.allocatedByConceptKey().getOrDefault(key, 0),
                    alloc.perTargetFreshness().getOrDefault(key, FreshnessStatus.READY),
                    t.beforeProficiency(),
                    t.beforeStatus(),
                    null,
                    null
            ));
        }
        return new ReassessmentPlanResponse(
                null,
                roleId,
                roleName != null ? roleName : label,
                ReassessmentPlanStatus.PROPOSED,
                ALGORITHM_VERSION,
                alloc.overallFreshness(),
                alloc.summary(),
                Math.min(10, Math.max(3, resolved.size() * 3)),
                alloc.selectedQuestions().size(),
                !alloc.selectedQuestions().isEmpty(),
                targetDtos,
                null,
                null,
                null
        );
    }

    private ReassessmentPlanResponse toPlanResponse(
            ReassessmentPlan plan,
            List<ReassessmentPlanTarget> targets,
            Map<String, FreshnessStatus> perTargetFreshness,
            int totalAllocated) {
        List<ReassessmentTargetDto> targetDtos = targets.stream()
                .map(t -> new ReassessmentTargetDto(
                        t.conceptId(),
                        t.conceptName(),
                        t.getGranularity(),
                        t.getTargetOrder(),
                        t.getPriorityScore(),
                        t.getReasonCode(),
                        t.getReasonParams(),
                        t.getAllocatedQuestionCount(),
                        perTargetFreshness.getOrDefault(t.getGranularity().name() + ":" + t.conceptId(), FreshnessStatus.READY),
                        t.getBeforeProficiency(),
                        t.getBeforeEvidenceStatus(),
                        t.getAfterProficiency(),
                        t.getAfterEvidenceStatus()
                ))
                .toList();
        return new ReassessmentPlanResponse(
                plan.getId(),
                plan.getRole() != null ? plan.getRole().getId() : null,
                plan.getRole() != null ? plan.getRole().getName() : null,
                plan.getStatus(),
                plan.getAlgorithmVersion(),
                plan.getFreshnessStatus(),
                plan.getFreshnessSummary(),
                plan.getRequestedQuestionCount(),
                totalAllocated,
                totalAllocated > 0 && plan.getStatus() == ReassessmentPlanStatus.PROPOSED,
                targetDtos,
                plan.getCreatedAt(),
                plan.getStartedAt(),
                plan.getCompletedAt()
        );
    }

    private List<WeaknessItemDto> pickNonOverlapping(List<WeaknessItemDto> items, int max) {
        List<WeaknessItemDto> picked = new ArrayList<>();
        Set<UUID> usedSkills = new HashSet<>();
        for (WeaknessItemDto item : items) {
            if (picked.size() >= max) {
                break;
            }
            if (usedSkills.add(item.parentSkillId())) {
                picked.add(item);
            }
        }
        return picked;
    }

    private boolean matchesTarget(Question q, ResolvedTarget t) {
        return switch (t.granularity()) {
            case SKILL -> q.getSkill().getId().equals(t.conceptId());
            case TOPIC -> q.getTopic() != null && q.getTopic().getId().equals(t.conceptId());
            case SUBTOPIC -> q.getSubtopic() != null && q.getSubtopic().getId().equals(t.conceptId());
        };
    }

    private static int difficultyPreferenceRank(Difficulty d, BigDecimal priorProf) {
        if (priorProf == null || priorProf.doubleValue() < 45.0) {
            return switch (d) {
                case EASY -> 0;
                case MEDIUM -> 1;
                case HARD -> 2;
            };
        }
        if (priorProf.doubleValue() < 70.0) {
            return switch (d) {
                case MEDIUM -> 0;
                case EASY -> 1;
                case HARD -> 2;
            };
        }
        return switch (d) {
            case HARD -> 0;
            case MEDIUM -> 1;
            case EASY -> 2;
        };
    }

    private Map<UUID, Integer> loadEncounterCounts(UUID userId) {
        Map<UUID, Integer> map = new HashMap<>();
        for (QuestionRepository.QuestionGroupEncounterCount ec : questionRepository.findGroupEncounterCountsForUser(userId)) {
            map.put(ec.getQuestionGroupId(), (int) ec.getEncounterCount());
        }
        return map;
    }

    private List<Question> loadValidPublishedQuestions() {
        Set<UUID> invalidatedIds = invalidationRepository.findAllInvalidatedQuestionIds();
        return questionRepository.findByActiveTrueAndReviewStatusOrderBySkillIdAscIdAsc(QuestionReviewStatus.PUBLISHED)
                .stream()
                .filter(q -> !invalidatedIds.contains(q.getId()))
                .toList();
    }

    private static String conceptKey(ConceptType type, Skill s, SkillTopic t, SkillSubtopic st) {
        return switch (type) {
            case SKILL -> s != null ? "SKILL:" + s.getId() : null;
            case TOPIC -> t != null ? "TOPIC:" + t.getId() : null;
            case SUBTOPIC -> st != null ? "SUBTOPIC:" + st.getId() : null;
        };
    }
}
