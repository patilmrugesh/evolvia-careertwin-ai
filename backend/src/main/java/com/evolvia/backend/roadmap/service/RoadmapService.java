package com.evolvia.backend.roadmap.service;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.dto.ResolvedSkillCompetency;
import com.evolvia.backend.assessment.entity.AssessmentAttempt;
import com.evolvia.backend.assessment.repository.AssessmentAttemptRepository;
import com.evolvia.backend.assessment.service.CompetencyResolutionService;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.RoleSkill;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.RoleSkillRepository;
import com.evolvia.backend.career.repository.SkillRepository;
import com.evolvia.backend.common.exception.ConflictException;
import com.evolvia.backend.common.exception.ResourceNotFoundException;
import com.evolvia.backend.roadmap.dto.GenerateRoadmapRequest;
import com.evolvia.backend.roadmap.dto.LearningPromptResponse;
import com.evolvia.backend.roadmap.dto.LearningResourceSummaryDto;
import com.evolvia.backend.roadmap.dto.RoadmapDetailResponse;
import com.evolvia.backend.roadmap.dto.RoadmapItemResponse;
import com.evolvia.backend.roadmap.dto.RoadmapSummaryResponse;
import com.evolvia.backend.roadmap.dto.UpdateTaskStatusRequest;
import com.evolvia.backend.roadmap.entity.GenerationBasis;
import com.evolvia.backend.roadmap.entity.LearningResource;
import com.evolvia.backend.roadmap.entity.LearningTaskStatus;
import com.evolvia.backend.roadmap.entity.ResourceDifficulty;
import com.evolvia.backend.roadmap.entity.ResourceType;
import com.evolvia.backend.roadmap.entity.Roadmap;
import com.evolvia.backend.roadmap.entity.RoadmapItem;
import com.evolvia.backend.roadmap.entity.RoadmapRevision;
import com.evolvia.backend.roadmap.entity.RoadmapStatus;
import com.evolvia.backend.roadmap.entity.TaskType;
import com.evolvia.backend.roadmap.repository.LearningResourceRepository;
import com.evolvia.backend.roadmap.repository.RoadmapItemRepository;
import com.evolvia.backend.roadmap.repository.RoadmapRepository;
import com.evolvia.backend.roadmap.repository.RoadmapRevisionRepository;
import com.evolvia.backend.skillgap.dto.SkillGapItemResponse;
import com.evolvia.backend.skillgap.dto.SkillGapStatus;
import com.evolvia.backend.skillgap.service.RoleEvaluationResult;
import com.evolvia.backend.skillgap.service.SkillGapService;
import com.evolvia.backend.taxonomy.entity.ConceptPrerequisite;
import com.evolvia.backend.taxonomy.repository.ConceptPrerequisiteRepository;
import com.evolvia.backend.user.entity.User;
import com.evolvia.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RoadmapService {

    public static final int DEFAULT_WEEKLY_HOURS = 10;
    public static final String TIMELINE_DISCLAIMER =
            "Estimated weekly milestones are pacing guides based on your weekly study hours, not guaranteed mastery timelines.";

    private final RoadmapRepository roadmapRepository;
    private final RoadmapItemRepository roadmapItemRepository;
    private final RoadmapRevisionRepository roadmapRevisionRepository;
    private final LearningResourceRepository learningResourceRepository;
    private final CareerRoleRepository careerRoleRepository;
    private final RoleSkillRepository roleSkillRepository;
    private final SkillRepository skillRepository;
    private final UserRepository userRepository;
    private final AssessmentAttemptRepository assessmentAttemptRepository;
    private final CompetencyResolutionService competencyResolutionService;
    private final SkillGapService skillGapService;
    private final LearningPromptService learningPromptService;
    private final ConceptPrerequisiteRepository conceptPrerequisiteRepository;

    @Transactional
    public GenerationOutcome generateRoadmapWithOutcome(UUID userId, GenerateRoadmapRequest request) {
        // Lock the existing User row to serialize concurrent initial roadmap creations for this student.
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));
        CareerRole role = careerRoleRepository.findById(request.roleId())
                .orElseThrow(() -> new ResourceNotFoundException("ROLE_NOT_FOUND", "Career role not found"));

        int weeklyHours = request.weeklyHours() != null ? request.weeklyHours() : DEFAULT_WEEKLY_HOURS;
        String preferredFormat = normalizeFormat(request.preferredFormat());

        Optional<Roadmap> existingActive = roadmapRepository.findActiveForUpdate(userId, role.getId(), RoadmapStatus.ACTIVE);

        if (existingActive.isPresent()) {
            Roadmap old = existingActive.get();
            RoadmapDetailResponse existingDetail = buildDetailResponse(old, userId);
            boolean sameConfig = Objects.equals(old.getWeeklyHours(), weeklyHours)
                    && Objects.equals(old.getPreferredFormat(), preferredFormat);
            if (sameConfig && !existingDetail.outdatedEvidence()) {
                return new GenerationOutcome(existingDetail, false);
            }

            List<RoadmapItem> oldItems = roadmapItemRepository.findDetailedByRoadmapIdOrderByPositionAsc(old.getId());
            Map<TaskEquivalenceKey, LearningTaskStatus> equivalentCompletions = extractCompletedEquivalenceMap(oldItems);
            Map<UUID, Set<UUID>> previousResourcesBySkill = extractResourcesBySkill(oldItems);
            Set<UUID> previousGapSkillIds = extractGapSkillIds(oldItems);
            old.archive();
            roadmapRepository.saveAndFlush(old);

            Roadmap created = createAndPersistRoadmap(
                    user, role, weeklyHours, preferredFormat, GenerationBasis.REGENERATION,
                    equivalentCompletions, previousResourcesBySkill, previousGapSkillIds
            );
            recordRevision(old, created, "REPLACED_BY_NEW_GENERATION");
            return new GenerationOutcome(buildDetailResponse(created, userId), true);
        }

        Roadmap created = createAndPersistRoadmap(
                user, role, weeklyHours, preferredFormat, GenerationBasis.INITIAL,
                Map.of(), Map.of(), Set.of()
        );
        return new GenerationOutcome(buildDetailResponse(created, userId), true);
    }

    @Transactional
    public RoadmapDetailResponse generateRoadmap(UUID userId, GenerateRoadmapRequest request) {
        return generateRoadmapWithOutcome(userId, request).roadmap();
    }

    public record GenerationOutcome(RoadmapDetailResponse roadmap, boolean createdNew) {}

    @Transactional
    public RoadmapDetailResponse regenerateRoadmap(UUID userId, UUID roadmapId) {
        Roadmap old = roadmapRepository.findByIdAndUserIdForUpdate(roadmapId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("ROADMAP_NOT_FOUND", "Roadmap not found"));

        if (old.getStatus() != RoadmapStatus.ACTIVE) {
            throw new ConflictException("ROADMAP_ARCHIVED", "Only an active roadmap can be regenerated");
        }

        List<RoadmapItem> oldItems = roadmapItemRepository.findDetailedByRoadmapIdOrderByPositionAsc(old.getId());
        Map<TaskEquivalenceKey, LearningTaskStatus> equivalentCompletions = extractCompletedEquivalenceMap(oldItems);
        Map<UUID, Set<UUID>> previousResourcesBySkill = extractResourcesBySkill(oldItems);
        Set<UUID> previousGapSkillIds = extractGapSkillIds(oldItems);

        old.archive();
        roadmapRepository.saveAndFlush(old);

        Roadmap created = createAndPersistRoadmap(
                old.getUser(),
                old.getRole(),
                old.getWeeklyHours(),
                old.getPreferredFormat(),
                GenerationBasis.REGENERATION,
                equivalentCompletions,
                previousResourcesBySkill,
                previousGapSkillIds
        );
        recordRevision(old, created, "EXPLICIT_REGENERATION");
        return buildDetailResponse(created, userId);
    }

    @Transactional(readOnly = true)
    public List<RoadmapSummaryResponse> listRoadmaps(UUID userId) {
        List<Roadmap> roadmaps = roadmapRepository.findByUserIdOrderByGeneratedAtDesc(userId);
        if (roadmaps.isEmpty()) {
            return List.of();
        }
        Map<UUID, ResolvedSkillCompetency> latestBySkill = competencyResolutionService.resolveLatestBySkill(userId);
        Map<UUID, List<RoleSkill>> roleSkillsCache = new HashMap<>();

        List<RoadmapSummaryResponse> summaries = new ArrayList<>(roadmaps.size());
        for (Roadmap roadmap : roadmaps) {
            UUID roleId = roadmap.getRole().getId();
            List<RoleSkill> roleSkills = roleSkillsCache.computeIfAbsent(
                    roleId, id -> roleSkillRepository.findByIdRoleIdOrderByWeightDescSkillIdAsc(id));
            Instant latestEvidenceAt = computeLatestEvidenceAt(roleSkills, latestBySkill);
            summaries.add(toSummaryResponse(roadmap, latestEvidenceAt));
        }
        return summaries;
    }

    @Transactional(readOnly = true)
    public RoadmapDetailResponse getRoadmap(UUID userId, UUID roadmapId) {
        Roadmap roadmap = roadmapRepository.findByIdAndUserId(roadmapId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("ROADMAP_NOT_FOUND", "Roadmap not found"));
        return buildDetailResponse(roadmap, userId);
    }

    @Transactional(readOnly = true)
    public Optional<RoadmapSummaryResponse> getLatestActiveRoadmapSummary(UUID userId,
                                                                        Map<UUID, ResolvedSkillCompetency> latestBySkill) {
        return roadmapRepository.findFirstByUserIdAndStatusOrderByGeneratedAtDesc(userId, RoadmapStatus.ACTIVE)
                .map(roadmap -> {
                    List<RoleSkill> roleSkills = roleSkillRepository
                            .findByIdRoleIdOrderByWeightDescSkillIdAsc(roadmap.getRole().getId());
                    Instant latestEvidenceAt = computeLatestEvidenceAt(roleSkills, latestBySkill);
                    return toSummaryResponse(roadmap, latestEvidenceAt);
                });
    }

    @Transactional
    public RoadmapItemResponse updateTaskStatus(UUID userId,
                                                UUID roadmapId,
                                                UUID itemId,
                                                UpdateTaskStatusRequest request) {
        Roadmap roadmap = roadmapRepository.findByIdAndUserIdForUpdate(roadmapId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("ROADMAP_NOT_FOUND", "Roadmap not found"));

        if (roadmap.getStatus() != RoadmapStatus.ACTIVE) {
            throw new ConflictException("ROADMAP_ARCHIVED", "Archived roadmaps cannot be modified");
        }

        RoadmapItem item = roadmapItemRepository.findByIdAndRoadmapId(itemId, roadmapId)
                .orElseThrow(() -> new ResourceNotFoundException("ROADMAP_ITEM_NOT_FOUND", "Roadmap item not found"));

        LearningTaskStatus requested = request.status();
        if (requested == LearningTaskStatus.REQUIREMENT_MET || requested == LearningTaskStatus.NEEDS_FURTHER_LEARNING) {
            throw new IllegalArgumentException(
                    "Mastery statuses (REQUIREMENT_MET, NEEDS_FURTHER_LEARNING) are derived from validated assessments and cannot be set manually.");
        }
        if (item.getTaskType() == TaskType.MAINTAIN) {
            throw new ConflictException(
                    "INVALID_STATUS_TRANSITION",
                    "Maintenance tasks reflect already-met competency and cannot be manually changed.");
        }
        if (item.getTaskType() == TaskType.ASSESS_FIRST && requested == LearningTaskStatus.READY_FOR_REASSESSMENT) {
            throw new ConflictException(
                    "INVALID_STATUS_TRANSITION",
                    "Baseline assessment tasks cannot be marked ready for reassessment; complete an assessment instead.");
        }

        item.updateStatus(requested, request.notes());
        roadmapItemRepository.saveAndFlush(item);

        List<RoadmapItem> allItems = roadmapItemRepository.findDetailedByRoadmapIdOrderByPositionAsc(roadmapId);
        int completedCount = (int) allItems.stream()
                .filter(ri -> RoadmapItem.isCompletedStatus(ri.getStatus()))
                .count();
        roadmap.updateTaskCounts(allItems.size(), completedCount);
        roadmapRepository.save(roadmap);

        return toItemResponse(item);
    }

    @Transactional(readOnly = true)
    public LearningPromptResponse generatePromptForSkill(UUID userId, UUID roadmapId, UUID skillId) {
        Roadmap roadmap = roadmapRepository.findByIdAndUserId(roadmapId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("ROADMAP_NOT_FOUND", "Roadmap not found"));

        List<RoadmapItem> items = roadmapItemRepository.findDetailedByRoadmapIdOrderByPositionAsc(roadmapId);
        List<RoadmapItem> skillItems = items.stream()
                .filter(ri -> ri.getSkill().getId().equals(skillId))
                .toList();

        if (skillItems.isEmpty()) {
            throw new ResourceNotFoundException("ROADMAP_SKILL_NOT_FOUND", "Skill is not part of this roadmap");
        }

        RoadmapItem primary = skillItems.get(0);
        List<RoleSkill> roleSkills = roleSkillRepository.findByIdRoleIdOrderByWeightDescSkillIdAsc(roadmap.getRole().getId());
        Map<UUID, ResolvedSkillCompetency> latestBySkill = competencyResolutionService.resolveLatestBySkill(userId);
        RoleEvaluationResult eval = skillGapService.evaluateRole(roadmap.getRole(), roleSkills, latestBySkill);

        ResolvedSkillCompetency comp = latestBySkill.get(skillId);
        Instant assessedAt = comp != null ? comp.assessedAt() : null;

        String prompt = learningPromptService.buildPrompt(
                roadmap.getRole().getName(),
                primary.getSkill().getName(),
                primary.getObjective(),
                primary.getEvidenceStatus(),
                primary.getMeasuredScore(),
                primary.getRequiredLevel(),
                eval.strengths(),
                eval.improvementAreas(),
                roadmap.getPreferredFormat(),
                assessedAt
        );

        return new LearningPromptResponse(
                roadmap.getId(),
                skillId,
                primary.getSkill().getName(),
                roadmap.getRole().getName(),
                primary.getMeasuredScore(),
                primary.getRequiredLevel(),
                roadmap.getPreferredFormat(),
                prompt,
                LearningPromptService.PROMPT_DISCLAIMER
        );
    }

    private Roadmap createAndPersistRoadmap(
            User user,
            CareerRole role,
            int weeklyHours,
            String preferredFormat,
            GenerationBasis basis,
            Map<TaskEquivalenceKey, LearningTaskStatus> equivalentCompletions,
            Map<UUID, Set<UUID>> previousResourcesBySkill,
            Set<UUID> previousGapSkillIds
    ) {
        List<RoleSkill> roleSkills = roleSkillRepository.findByIdRoleIdOrderByWeightDescSkillIdAsc(role.getId());
        Map<UUID, ResolvedSkillCompetency> latestBySkill = competencyResolutionService.resolveLatestBySkill(user.getId());
        RoleEvaluationResult eval = skillGapService.evaluateRole(role, roleSkills, latestBySkill);

        List<UUID> skillIds = roleSkills.stream().map(rs -> rs.getSkill().getId()).toList();
        Map<UUID, List<LearningResource>> resourcesBySkill = new HashMap<>();
        for (LearningResource lr : learningResourceRepository.findActiveBySkillIds(skillIds)) {
            resourcesBySkill.computeIfAbsent(lr.getSkill().getId(), k -> new ArrayList<>()).add(lr);
        }

        Map<UUID, Skill> skillMap = new HashMap<>();
        for (Skill s : skillRepository.findAllById(skillIds)) {
            skillMap.put(s.getId(), s);
        }

        Map<UUID, AssessmentAttempt> attemptCache = new HashMap<>();
        Instant evidenceSnapshotAt = computeLatestEvidenceAt(roleSkills, latestBySkill);

        Roadmap roadmap = Roadmap.builder()
                .id(UUID.randomUUID())
                .user(user)
                .role(role)
                .status(RoadmapStatus.ACTIVE)
                .generationBasis(basis)
                .totalTasks(0)
                .completedTasks(0)
                .weeklyHours(weeklyHours)
                .preferredFormat(preferredFormat)
                .generatedAt(Instant.now())
                .evidenceSnapshotAt(evidenceSnapshotAt)
                .build();
        roadmapRepository.save(roadmap);

        List<PlannedTask> planned = planTasks(eval, resourcesBySkill, preferredFormat, previousResourcesBySkill, previousGapSkillIds);
        int weeklyMinutesBudget = weeklyHours * 60;
        int currentWeek = 1;
        int weekMinutesUsed = 0;
        int position = 1;
        int completedCount = 0;

        List<RoadmapItem> itemsToSave = new ArrayList<>(planned.size());
        for (PlannedTask task : planned) {
            if (weekMinutesUsed > 0 && weekMinutesUsed + task.estimatedMinutes() > weeklyMinutesBudget) {
                currentWeek++;
                weekMinutesUsed = 0;
            }
            weekMinutesUsed += task.estimatedMinutes();

            UUID resourceId = task.resource() != null ? task.resource().getId() : null;
            TaskEquivalenceKey eqKey = new TaskEquivalenceKey(
                    task.skillGap().skillId(), task.taskType(), resourceId, task.objective());
            LearningTaskStatus initialStatus = equivalentCompletions.getOrDefault(eqKey, task.defaultStatus());
            Instant completedAt = RoadmapItem.isCompletedStatus(initialStatus) ? Instant.now() : null;
            if (completedAt != null) {
                completedCount++;
            }

            AssessmentAttempt sourceAttempt = null;
            if (task.skillGap().sourceAttemptId() != null) {
                sourceAttempt = attemptCache.computeIfAbsent(
                        task.skillGap().sourceAttemptId(),
                        id -> assessmentAttemptRepository.findById(id).orElse(null));
            }

            RoadmapItem item = RoadmapItem.builder()
                    .id(UUID.randomUUID())
                    .roadmap(roadmap)
                    .skill(skillMap.get(task.skillGap().skillId()))
                    .position(position++)
                    .taskType(task.taskType())
                    .title(task.title())
                    .objective(task.objective())
                    .status(initialStatus)
                    .resource(task.resource())
                    .estimatedMinutes(task.estimatedMinutes())
                    .weekNumber(currentWeek)
                    .evidenceStatus(task.skillGap().status() == SkillGapStatus.UNKNOWN
                            ? EvidenceStatus.UNKNOWN : EvidenceStatus.MEASURED)
                    .measuredScore(task.skillGap().measuredScore())
                    .requiredLevel(task.skillGap().requiredLevel())
                    .gap(task.skillGap().gap())
                    .priority(task.skillGap().priority())
                    .sourceAttempt(sourceAttempt)
                    .completedAt(completedAt)
                    .build();
            itemsToSave.add(item);
        }

        roadmapItemRepository.saveAll(itemsToSave);
        roadmap.updateTaskCounts(itemsToSave.size(), completedCount);
        return roadmapRepository.save(roadmap);
    }

    private List<PlannedTask> planTasks(
            RoleEvaluationResult eval,
            Map<UUID, List<LearningResource>> resourcesBySkill,
            String preferredFormat,
            Map<UUID, Set<UUID>> previousResourcesBySkill,
            Set<UUID> previousGapSkillIds
    ) {
        List<SkillGapItemResponse> gaps = new ArrayList<>();
        List<SkillGapItemResponse> unknowns = new ArrayList<>();
        List<SkillGapItemResponse> met = new ArrayList<>();

        for (SkillGapItemResponse item : eval.skills()) {
            switch (item.status()) {
                case NEEDS_IMPROVEMENT -> gaps.add(item);
                case UNKNOWN -> unknowns.add(item);
                case REQUIREMENT_MET -> met.add(item);
            }
        }

        // Order gaps by prerequisite first (when both are gaps), then priority DESC, weight DESC
        gaps = sortWithPrerequisites(gaps);

        List<PlannedTask> tasks = new ArrayList<>();

        for (SkillGapItemResponse unknown : unknowns) {
            tasks.add(new PlannedTask(
                    unknown,
                    TaskType.ASSESS_FIRST,
                    "Assess baseline competency in " + unknown.skillName(),
                    "Complete an assessment covering " + unknown.skillName()
                            + " (role target " + fmt(unknown.requiredLevel())
                            + "%) before starting targeted remediation.",
                    null,
                    30,
                    LearningTaskStatus.NOT_STARTED
            ));
        }

        // Rule 2: Measured skill gaps -> LEARN + optional PRACTICE + REASSESS
        for (SkillGapItemResponse gapItem : gaps) {
            List<LearningResource> candidates = resourcesBySkill.getOrDefault(gapItem.skillId(), List.of());
            Set<UUID> previouslyUsed = previousResourcesBySkill.getOrDefault(gapItem.skillId(), Set.of());

            LearningResource primary = selectBestResource(
                    candidates, gapItem.measuredScore(), preferredFormat, previouslyUsed, false);

            StringBuilder learnObjective = new StringBuilder(String.format(
                    "Raise %s from %s%% toward the %s%% %s target (gap: %s pts).",
                    gapItem.skillName(),
                    fmt(gapItem.measuredScore()),
                    fmt(gapItem.requiredLevel()),
                    eval.role().getName(),
                    fmt(gapItem.gap())
            ));

            if (preferredFormat != null && primary != null
                    && !primary.getResourceType().name().equalsIgnoreCase(preferredFormat)) {
                learnObjective.append(" Preferred format ")
                        .append(preferredFormat)
                        .append(" is unavailable for ")
                        .append(gapItem.skillName())
                        .append("; selected ")
                        .append(primary.getResourceType().name())
                        .append(" fallback.");
            }

            LearningTaskStatus learnDefaultStatus = previousGapSkillIds.contains(gapItem.skillId())
                    ? LearningTaskStatus.NEEDS_FURTHER_LEARNING
                    : LearningTaskStatus.NOT_STARTED;

            tasks.add(new PlannedTask(
                    gapItem,
                    TaskType.LEARN,
                    primary != null ? primary.getTitle() : "Study " + gapItem.skillName() + " fundamentals",
                    learnObjective.toString(),
                    primary,
                    primary != null ? primary.getEstimatedMinutes() : 90,
                    learnDefaultStatus
            ));

            if (gapItem.gap() != null && gapItem.gap().compareTo(new BigDecimal("15.00")) >= 0) {
                Set<UUID> excludeLearn = new HashSet<>(previouslyUsed);
                if (primary != null) {
                    excludeLearn.add(primary.getId());
                }
                LearningResource practice = selectBestResource(
                        candidates, gapItem.measuredScore(), "EXERCISE", excludeLearn, true);
                if (practice != null && (primary == null || !practice.getId().equals(primary.getId()))) {
                    tasks.add(new PlannedTask(
                            gapItem,
                            TaskType.PRACTICE,
                            "Applied practice: " + practice.getTitle(),
                            "Apply " + gapItem.skillName() + " concepts through hands-on exercises before reassessment.",
                            practice,
                            practice.getEstimatedMinutes(),
                            LearningTaskStatus.NOT_STARTED
                    ));
                }
            }

            tasks.add(new PlannedTask(
                    gapItem,
                    TaskType.REASSESS,
                    "Reassess " + gapItem.skillName() + " competency",
                    "Take a fresh assessment covering " + gapItem.skillName()
                            + " to verify whether your validated score improves toward "
                            + fmt(gapItem.requiredLevel()) + "%.",
                    null,
                    25,
                    LearningTaskStatus.NOT_STARTED
            ));
        }

        // Rule 3: Requirements already met -> concise maintenance only (evidence-derived REQUIREMENT_MET)
        for (SkillGapItemResponse metItem : met) {
            tasks.add(new PlannedTask(
                    metItem,
                    TaskType.MAINTAIN,
                    "Maintain " + metItem.skillName() + " proficiency",
                    "Your validated score (" + fmt(metItem.measuredScore())
                            + "%) already meets the " + fmt(metItem.requiredLevel())
                            + "% target. No remedial study needed; periodically reassess to keep evidence current.",
                    null,
                    20,
                    LearningTaskStatus.REQUIREMENT_MET
            ));
        }

        return tasks;
    }

    private List<SkillGapItemResponse> sortWithPrerequisites(List<SkillGapItemResponse> gaps) {
        if (gaps.size() <= 1) {
            return gaps;
        }
        Set<String> gapNames = new HashSet<>();
        for (SkillGapItemResponse g : gaps) {
            gapNames.add(g.skillName());
        }

        List<SkillGapItemResponse> remaining = new ArrayList<>(gaps);
        remaining.sort(Comparator
                .comparing(SkillGapItemResponse::priority, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(SkillGapItemResponse::weight, Comparator.reverseOrder())
                .thenComparing(SkillGapItemResponse::skillId));

        Map<String, Set<String>> skillPrerequisites = new HashMap<>();
        for (ConceptPrerequisite cp : conceptPrerequisiteRepository.findAllWithConcepts()) {
            if (cp.getTargetSkill() != null && cp.getPrerequisiteSkill() != null
                    && cp.getTargetTopic() == null && cp.getTargetSubtopic() == null
                    && cp.getPrerequisiteTopic() == null && cp.getPrerequisiteSubtopic() == null) {
                skillPrerequisites
                        .computeIfAbsent(cp.getTargetSkill().getName(), k -> new HashSet<>())
                        .add(cp.getPrerequisiteSkill().getName());
            }
        }

        List<SkillGapItemResponse> ordered = new ArrayList<>(gaps.size());
        Set<String> placed = new HashSet<>();

        while (!remaining.isEmpty()) {
            SkillGapItemResponse chosen = null;
            for (SkillGapItemResponse candidate : remaining) {
                Set<String> prereqs = skillPrerequisites.getOrDefault(candidate.skillName(), Set.of());
                boolean allGapPrereqsPlaced = true;
                for (String prereq : prereqs) {
                    if (gapNames.contains(prereq) && !placed.contains(prereq)) {
                        allGapPrereqsPlaced = false;
                        break;
                    }
                }
                if (allGapPrereqsPlaced) {
                    chosen = candidate;
                    break;
                }
            }
            if (chosen == null) {
                chosen = remaining.get(0);
            }
            ordered.add(chosen);
            placed.add(chosen.skillName());
            remaining.remove(chosen);
        }
        return ordered;
    }

    private LearningResource selectBestResource(
            List<LearningResource> candidates,
            BigDecimal measuredScore,
            String preferredFormat,
            Set<UUID> avoidIds,
            boolean preferPracticeTypes
    ) {
        if (candidates.isEmpty()) {
            return null;
        }
        ResourceDifficulty targetDiff = targetDifficulty(measuredScore);
        List<LearningResource> pool = candidates.stream()
                .filter(r -> !avoidIds.contains(r.getId()))
                .toList();
        if (pool.isEmpty()) {
            pool = candidates;
        }

        return pool.stream()
                .max(Comparator.comparingInt(r -> scoreResource(r, targetDiff, preferredFormat, preferPracticeTypes)))
                .orElse(pool.get(0));
    }

    private int scoreResource(LearningResource r,
                              ResourceDifficulty targetDiff,
                              String preferredFormat,
                              boolean preferPracticeTypes) {
        int score = 0;
        if (r.getDifficulty() == targetDiff) {
            score += 10;
        } else if (Math.abs(r.getDifficulty().ordinal() - targetDiff.ordinal()) == 1) {
            score += 4;
        }
        if (preferredFormat != null && r.getResourceType().name().equalsIgnoreCase(preferredFormat)) {
            score += 8;
        }
        if (preferPracticeTypes && (r.getResourceType() == ResourceType.EXERCISE
                || r.getResourceType() == ResourceType.INTERACTIVE)) {
            score += 6;
        }
        return score;
    }

    private ResourceDifficulty targetDifficulty(BigDecimal measuredScore) {
        if (measuredScore == null || measuredScore.compareTo(new BigDecimal("40.00")) < 0) {
            return ResourceDifficulty.EASY;
        }
        if (measuredScore.compareTo(new BigDecimal("70.00")) < 0) {
            return ResourceDifficulty.MEDIUM;
        }
        return ResourceDifficulty.HARD;
    }

    private void recordRevision(Roadmap old, Roadmap replacement, String reason) {
        RoadmapRevision revision = RoadmapRevision.builder()
                .id(UUID.randomUUID())
                .originalRoadmap(old)
                .supersededByRoadmap(replacement)
                .archivedAt(Instant.now())
                .archivedReason(reason)
                .completedTasks(old.getCompletedTasks())
                .totalTasks(old.getTotalTasks())
                .build();
        roadmapRevisionRepository.save(revision);
    }

    private Map<TaskEquivalenceKey, LearningTaskStatus> extractCompletedEquivalenceMap(List<RoadmapItem> items) {
        Map<TaskEquivalenceKey, LearningTaskStatus> map = new HashMap<>();
        for (RoadmapItem item : items) {
            if (RoadmapItem.isCompletedStatus(item.getStatus())) {
                UUID resourceId = item.getResource() != null ? item.getResource().getId() : null;
                map.put(new TaskEquivalenceKey(
                        item.getSkill().getId(), item.getTaskType(), resourceId, item.getObjective()),
                        item.getStatus());
            }
        }
        return map;
    }

    private Set<UUID> extractGapSkillIds(List<RoadmapItem> items) {
        Set<UUID> gapSkills = new HashSet<>();
        for (RoadmapItem item : items) {
            if (item.getTaskType() == TaskType.LEARN && item.getGap() != null
                    && item.getGap().compareTo(BigDecimal.ZERO) > 0) {
                gapSkills.add(item.getSkill().getId());
            }
        }
        return gapSkills;
    }

    private Map<UUID, Set<UUID>> extractResourcesBySkill(List<RoadmapItem> items) {
        Map<UUID, Set<UUID>> map = new HashMap<>();
        for (RoadmapItem item : items) {
            if (item.getResource() != null) {
                map.computeIfAbsent(item.getSkill().getId(), k -> new HashSet<>()).add(item.getResource().getId());
            }
        }
        return map;
    }

    private RoadmapDetailResponse buildDetailResponse(Roadmap roadmap, UUID userId) {
        List<RoadmapItem> items = roadmapItemRepository.findDetailedByRoadmapIdOrderByPositionAsc(roadmap.getId());
        List<RoleSkill> roleSkills = roleSkillRepository.findByIdRoleIdOrderByWeightDescSkillIdAsc(roadmap.getRole().getId());
        Map<UUID, ResolvedSkillCompetency> latestBySkill = competencyResolutionService.resolveLatestBySkill(userId);
        Instant latestEvidenceAt = computeLatestEvidenceAt(roleSkills, latestBySkill);
        boolean outdated = isOutdated(roadmap, latestEvidenceAt);

        String reassessmentGuidance = outdated
                ? "New validated assessment results are available since this roadmap was generated. Regenerate to adapt your tasks."
                : "Complete your active learning tasks and take a fresh assessment to update your validated competencies.";

        return new RoadmapDetailResponse(
                roadmap.getId(),
                roadmap.getRole().getId(),
                roadmap.getRole().getName(),
                roadmap.getRole().getDescription(),
                roadmap.getStatus(),
                roadmap.getGenerationBasis(),
                roadmap.getTotalTasks(),
                roadmap.getCompletedTasks(),
                computeCompletionPercent(roadmap.getCompletedTasks(), roadmap.getTotalTasks()),
                roadmap.getWeeklyHours(),
                roadmap.getPreferredFormat(),
                roadmap.getGeneratedAt(),
                roadmap.getEvidenceSnapshotAt(),
                outdated,
                latestEvidenceAt,
                reassessmentGuidance,
                TIMELINE_DISCLAIMER,
                items.stream().map(this::toItemResponse).toList()
        );
    }

    private RoadmapSummaryResponse toSummaryResponse(Roadmap roadmap, Instant latestEvidenceAt) {
        return new RoadmapSummaryResponse(
                roadmap.getId(),
                roadmap.getRole().getId(),
                roadmap.getRole().getName(),
                roadmap.getStatus(),
                roadmap.getGenerationBasis(),
                roadmap.getTotalTasks(),
                roadmap.getCompletedTasks(),
                computeCompletionPercent(roadmap.getCompletedTasks(), roadmap.getTotalTasks()),
                roadmap.getWeeklyHours(),
                roadmap.getPreferredFormat(),
                roadmap.getGeneratedAt(),
                roadmap.getEvidenceSnapshotAt(),
                isOutdated(roadmap, latestEvidenceAt),
                latestEvidenceAt
        );
    }

    private RoadmapItemResponse toItemResponse(RoadmapItem item) {
        LearningResourceSummaryDto resourceDto = null;
        if (item.getResource() != null) {
            LearningResource lr = item.getResource();
            resourceDto = new LearningResourceSummaryDto(
                    lr.getId(),
                    lr.getTitle(),
                    lr.getTopicIdentifier(),
                    lr.getDifficulty(),
                    lr.getResourceType(),
                    lr.getProvider(),
                    lr.getUrl(),
                    lr.getEstimatedMinutes(),
                    lr.getPrerequisiteNote()
            );
        }
        return new RoadmapItemResponse(
                item.getId(),
                item.getSkill().getId(),
                item.getSkill().getName(),
                item.getSkill().getCategory(),
                item.getPosition(),
                item.getTaskType(),
                item.getTitle(),
                item.getObjective(),
                item.getStatus(),
                item.getEstimatedMinutes(),
                item.getWeekNumber(),
                item.getEvidenceStatus(),
                item.getMeasuredScore(),
                item.getRequiredLevel(),
                item.getGap(),
                item.getPriority(),
                item.getSourceAttempt() != null ? item.getSourceAttempt().getId() : null,
                item.getCompletedAt(),
                item.getNotes(),
                resourceDto
        );
    }

    private Instant computeLatestEvidenceAt(List<RoleSkill> roleSkills,
                                            Map<UUID, ResolvedSkillCompetency> latestBySkill) {
        Instant latest = null;
        for (RoleSkill rs : roleSkills) {
            ResolvedSkillCompetency comp = latestBySkill.get(rs.getSkill().getId());
            if (comp != null && comp.assessedAt() != null) {
                if (latest == null || comp.assessedAt().isAfter(latest)) {
                    latest = comp.assessedAt();
                }
            }
        }
        return latest;
    }

    private boolean isOutdated(Roadmap roadmap, Instant latestEvidenceAt) {
        if (roadmap.getStatus() != RoadmapStatus.ACTIVE || latestEvidenceAt == null) {
            return false;
        }
        return roadmap.getEvidenceSnapshotAt() == null
                || latestEvidenceAt.isAfter(roadmap.getEvidenceSnapshotAt());
    }

    private BigDecimal computeCompletionPercent(int completed, int total) {
        if (total <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(completed)
                .multiply(new BigDecimal("100"))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    private String normalizeFormat(String format) {
        if (format == null || format.isBlank()) {
            return null;
        }
        return format.trim().toUpperCase(Locale.ROOT);
    }

    private String fmt(BigDecimal val) {
        return val == null ? "0" : val.stripTrailingZeros().toPlainString();
    }

    private record TaskEquivalenceKey(UUID skillId, TaskType taskType, UUID resourceId, String objective) {}

    private record PlannedTask(
            SkillGapItemResponse skillGap,
            TaskType taskType,
            String title,
            String objective,
            LearningResource resource,
            int estimatedMinutes,
            LearningTaskStatus defaultStatus
    ) {}
}

