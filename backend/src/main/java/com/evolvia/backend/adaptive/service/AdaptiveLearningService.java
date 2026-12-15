package com.evolvia.backend.adaptive.service;

import com.evolvia.backend.adaptive.dto.AdaptiveRecommendationResponse;
import com.evolvia.backend.adaptive.dto.AdaptiveTutorPromptResponse;
import com.evolvia.backend.adaptive.dto.CreateLearningSessionRequest;
import com.evolvia.backend.adaptive.dto.LearningSessionResponse;
import com.evolvia.backend.adaptive.dto.ResourceFeedbackResponse;
import com.evolvia.backend.adaptive.dto.SubmitResourceFeedbackRequest;
import com.evolvia.backend.adaptive.dto.UpdateLearningSessionRequest;
import com.evolvia.backend.adaptive.entity.AdaptiveStrategyHistory;
import com.evolvia.backend.adaptive.entity.DiscoveredResource;
import com.evolvia.backend.adaptive.entity.DiscoveredResourceConcept;
import com.evolvia.backend.adaptive.entity.FeedbackRating;
import com.evolvia.backend.adaptive.entity.LearningSession;
import com.evolvia.backend.adaptive.entity.LearningSessionStatus;
import com.evolvia.backend.adaptive.entity.LearningStrategy;
import com.evolvia.backend.adaptive.entity.ProviderCode;
import com.evolvia.backend.adaptive.entity.ResourceFeedback;
import com.evolvia.backend.adaptive.repository.AdaptiveStrategyHistoryRepository;
import com.evolvia.backend.adaptive.repository.DiscoveredResourceConceptRepository;
import com.evolvia.backend.adaptive.repository.DiscoveredResourceRepository;
import com.evolvia.backend.adaptive.repository.LearningSessionRepository;
import com.evolvia.backend.adaptive.repository.ResourceFeedbackRepository;
import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.SkillRepository;
import com.evolvia.backend.common.exception.ConflictException;
import com.evolvia.backend.common.exception.ResourceNotFoundException;
import com.evolvia.backend.competency.config.CompetencyProperties;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.entity.StudentCompetencyProfile;
import com.evolvia.backend.competency.repository.StudentCompetencyProfileRepository;
import com.evolvia.backend.diagnostic.dto.WeaknessItemDto;
import com.evolvia.backend.diagnostic.dto.WeaknessOverviewResponse;
import com.evolvia.backend.diagnostic.entity.FreshnessStatus;
import com.evolvia.backend.diagnostic.entity.ReassessmentPlan;
import com.evolvia.backend.diagnostic.entity.ReassessmentPlanTarget;
import com.evolvia.backend.diagnostic.repository.ReassessmentPlanRepository;
import com.evolvia.backend.diagnostic.service.WeaknessDetectionService;
import com.evolvia.backend.profile.entity.StudentProfile;
import com.evolvia.backend.profile.repository.StudentProfileRepository;
import com.evolvia.backend.roadmap.entity.LearningResource;
import com.evolvia.backend.roadmap.entity.Roadmap;
import com.evolvia.backend.roadmap.repository.LearningResourceRepository;
import com.evolvia.backend.roadmap.repository.RoadmapRepository;
import com.evolvia.backend.roadmap.service.LearningPromptService;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.taxonomy.repository.SkillSubtopicRepository;
import com.evolvia.backend.taxonomy.repository.SkillTopicRepository;
import com.evolvia.backend.user.entity.User;
import com.evolvia.backend.user.repository.UserRepository;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class AdaptiveLearningService {

    private static final long DISCOVERY_DEADLINE_MS = 2500L;
    private static final long CACHE_TTL_SECONDS = 86400L;

    private final WeaknessDetectionService weaknessDetectionService;
    private final AdaptiveStrategyEngine strategyEngine;
    private final List<ResourceDiscoveryProvider> discoveryProviders;
    private final ResourceRankingService rankingService;
    private final UrlSafetyValidator urlValidator;
    private final ProviderQuotaService quotaService;
    private final LearningPromptService learningPromptService;

    private final DiscoveredResourceRepository discoveredResourceRepository;
    private final DiscoveredResourceConceptRepository discoveredConceptRepository;
    private final AdaptiveStrategyHistoryRepository strategyHistoryRepository;
    private final LearningSessionRepository sessionRepository;
    private final ResourceFeedbackRepository feedbackRepository;

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CareerRoleRepository careerRoleRepository;
    private final SkillRepository skillRepository;
    private final SkillTopicRepository topicRepository;
    private final SkillSubtopicRepository subtopicRepository;
    private final LearningResourceRepository curatedResourceRepository;
    private final RoadmapRepository roadmapRepository;
    private final ReassessmentPlanRepository reassessmentPlanRepository;
    private final StudentCompetencyProfileRepository competencyProfileRepository;
    private final CompetencyProperties competencyProperties;

    @org.springframework.beans.factory.annotation.Value("${app.adaptive-learning.enabled:true}")
    private boolean adaptiveLearningEnabled = true;

    private final ExecutorService discoveryPool = Executors.newFixedThreadPool(4);

    @PreDestroy
    void shutdownPool() {
        discoveryPool.shutdownNow();
    }

    @Transactional
    public AdaptiveRecommendationResponse getRecommendations(
            UUID userId,
            UUID requestedRoleId,
            Integer availableMinutesParam,
            boolean includeExternalDiscovery) {

        int availableMinutes = availableMinutesParam != null ? Math.max(10, Math.min(240, availableMinutesParam)) : 30;
        WeaknessOverviewResponse overview = weaknessDetectionService.analyzeUser(userId, requestedRoleId, 0, 10);

        String preferredFormat = roadmapRepository.findByUserIdOrderByGeneratedAtDesc(userId).stream()
                .map(Roadmap::getPreferredFormat)
                .filter(f -> f != null && !f.isBlank())
                .findFirst()
                .orElse(null);

        List<AdaptiveStrategyHistory> history = strategyHistoryRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<LearningSession> recentSessions = sessionRepository.findTop20ByUserIdOrderByCreatedAtDesc(userId);
        List<ResourceFeedback> activeFeedback = feedbackRepository.findByUserIdAndActiveTrueOrderByUpdatedAtDesc(userId);

        Map<ProviderCode, String> providerStatuses = buildProviderStatuses();

        List<WeaknessItemDto> priorityItems = new ArrayList<>();
        priorityItems.addAll(overview.weaknesses());
        if (priorityItems.size() < 5) {
            for (WeaknessItemDto dn : overview.diagnosticNeeds()) {
                if (priorityItems.size() >= 5) break;
                priorityItems.add(dn);
            }
        }
        if (priorityItems.size() > 5) {
            priorityItems = priorityItems.subList(0, 5);
        }

        List<AdaptiveRecommendationResponse.AdaptiveConceptRecommendationDto> recommendations = new ArrayList<>();
        for (WeaknessItemDto item : priorityItems) {
            AdaptiveStrategyEngine.StrategyContext ctx = buildStrategyContext(
                    item, preferredFormat, availableMinutes, history, recentSessions);
            AdaptiveStrategyEngine.StrategyDecision decision = strategyEngine.selectStrategy(ctx);

            List<ResourceDiscoveryProvider.DiscoveredCandidate> candidates = gatherResources(
                    item, includeExternalDiscovery);

            Set<UUID> excludedIds = new HashSet<>();
            Map<UUID, FeedbackRating> feedbackMap = new HashMap<>();
            for (ResourceFeedback rf : activeFeedback) {
                if (rf.getGranularity() == item.granularity() && rf.conceptId().equals(item.conceptId())) {
                    UUID rid = rf.resourceId();
                    feedbackMap.put(rid, rf.getRating());
                    if (rf.getRating() == FeedbackRating.NOT_HELPFUL) {
                        excludedIds.add(rid);
                    }
                }
            }

            Set<UUID> attemptedResourceIds = new HashSet<>();
            for (LearningSession ls : recentSessions) {
                if (ls.getGranularity() == item.granularity() && ls.conceptId().equals(item.conceptId())) {
                    if (ls.getCuratedResource() != null) attemptedResourceIds.add(ls.getCuratedResource().getId());
                    if (ls.getDiscoveredResource() != null) attemptedResourceIds.add(ls.getDiscoveredResource().getId());
                }
            }

            List<ResourceRankingService.RankedResource> ranked = rankingService.rankCandidates(
                    candidates,
                    new ResourceRankingService.RankingContext(
                            decision.selectedStrategy(),
                            item.proficiencyScore(),
                            preferredFormat,
                            availableMinutes,
                            excludedIds,
                            feedbackMap,
                            attemptedResourceIds
                    )
            );

            int freshQuestions = item.unseenQuestionsAvailable() + item.lowExposureQuestionsAvailable();
            boolean reassessmentRecommended = !decision.consolidationBreakRecommended()
                    && item.freshnessStatus() != FreshnessStatus.BLOCKED_NO_FRESH_QUESTIONS
                    && freshQuestions > 0;
            String nextAction = resolveNextAction(item, decision, reassessmentRecommended);

            List<AdaptiveRecommendationResponse.RankedResourceDto> rankedDtos = ranked.stream()
                    .limit(4)
                    .map(r -> new AdaptiveRecommendationResponse.RankedResourceDto(
                            r.curatedResourceId(),
                            r.discoveredResourceId(),
                            r.providerCode(),
                            r.title(),
                            r.summary(),
                            r.canonicalUrl(),
                            r.resourceType(),
                            r.difficulty(),
                            r.estimatedMinutes(),
                            r.metadataVerified(),
                            r.metadataStatus(),
                            r.attributionText(),
                            r.licenseName(),
                            r.rankScore(),
                            r.exposurePenalty(),
                            r.skillLevelFallback()
                    ))
                    .toList();

            recommendations.add(new AdaptiveRecommendationResponse.AdaptiveConceptRecommendationDto(
                    item.conceptId(),
                    item.conceptName(),
                    item.granularity(),
                    item.parentSkillId(),
                    item.parentSkillName(),
                    item.diagnosticCategory(),
                    item.proficiencyScore(),
                    item.evidenceStatus(),
                    decision.selectedStrategy(),
                    decision.score(),
                    decision.reasonCode(),
                    decision.explanation(),
                    decision.consolidationBreakRecommended(),
                    decision.rotatedFromPrevious(),
                    freshQuestions,
                    reassessmentRecommended,
                    nextAction,
                    item.possibleMisconceptions(),
                    rankedDtos
            ));
        }

        return new AdaptiveRecommendationResponse(
                AdaptiveStrategyEngine.ALGORITHM_VERSION,
                ResourceRankingService.ALGORITHM_VERSION,
                overview.roleId(),
                overview.roleName(),
                availableMinutes,
                providerStatuses,
                recommendations
        );
    }

    @Transactional(readOnly = true)
    public List<AdaptiveRecommendationResponse.RankedResourceDto> getSkillResources(UUID skillId, boolean includeExternal) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("SKILL_NOT_FOUND", "Skill not found"));
        List<ResourceDiscoveryProvider.DiscoveredCandidate> raw = new ArrayList<>();
        for (ResourceDiscoveryProvider provider : discoveryProviders) {
            if (provider.providerCode() == ProviderCode.CURATED && provider.isEnabled()) {
                raw.addAll(provider.discover(new ResourceDiscoveryProvider.DiscoveryQuery(
                        skill.getId(), skill.getName(), null, null, null, null, skill.getName())));
            }
        }
        List<UUID> topicIds = topicRepository.findBySkillIdAndActiveTrueOrderByDisplayOrderAsc(skillId)
                .stream().map(SkillTopic::getId).toList();
        for (DiscoveredResourceConcept drc : discoveredConceptRepository.findActiveForSkillOrTopics(skillId, topicIds.isEmpty() ? List.of(UUID.randomUUID()) : topicIds, Instant.now())) {
            DiscoveredResource dr = drc.getDiscoveredResource();
            raw.add(new ResourceDiscoveryProvider.DiscoveredCandidate(
                    null, dr.getId(), dr.getProviderCode(), dr.getExternalId(),
                    dr.getTitle(), dr.getSummary(), dr.getCanonicalUrl(), dr.getResourceType(),
                    dr.getDifficulty(), dr.getEstimatedMinutes(), dr.isMetadataVerified(),
                    dr.getAttributionText(), dr.getLicenseName(), drc.getRelevanceScore().doubleValue()
            ));
        }
        List<ResourceRankingService.RankedResource> ranked = rankingService.rankCandidates(
                raw,
                new ResourceRankingService.RankingContext(
                        LearningStrategy.FOUNDATIONAL_CONCEPT,
                        BigDecimal.valueOf(50),
                        null,
                        30,
                        Set.of(),
                        Map.of(),
                        Set.of()
                )
        );
        return ranked.stream()
                .limit(8)
                .map(r -> new AdaptiveRecommendationResponse.RankedResourceDto(
                        r.curatedResourceId(), r.discoveredResourceId(), r.providerCode(),
                        r.title(), r.summary(), r.canonicalUrl(), r.resourceType(),
                        r.difficulty(), r.estimatedMinutes(), r.metadataVerified(),
                        r.metadataStatus(), r.attributionText(), r.licenseName(),
                        r.rankScore(), r.exposurePenalty(), r.skillLevelFallback()))
                .toList();
    }

    @Transactional
    public LearningSessionResponse createSession(UUID userId, CreateLearningSessionRequest req) {
        if (req.clientRequestId() != null && !req.clientRequestId().isBlank()) {
            Optional<LearningSession> existing = sessionRepository.findByUserIdAndClientRequestId(userId, req.clientRequestId());
            if (existing.isPresent()) {
                return toSessionResponse(existing.get());
            }
        }
        if (req.curatedResourceId() != null && req.discoveredResourceId() != null) {
            throw new IllegalArgumentException("Specify either curatedResourceId or discoveredResourceId, not both");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));
        CareerRole role = req.roleId() != null
                ? careerRoleRepository.findById(req.roleId()).orElse(null)
                : null;

        Skill skill = null;
        SkillTopic topic = null;
        SkillSubtopic subtopic = null;
        String objective;
        switch (req.granularity()) {
            case SKILL -> {
                skill = skillRepository.findById(req.conceptId())
                        .orElseThrow(() -> new ResourceNotFoundException("SKILL_NOT_FOUND", "Skill not found"));
                objective = "Strengthen " + skill.getName() + " core competencies.";
            }
            case TOPIC -> {
                topic = topicRepository.findById(req.conceptId())
                        .orElseThrow(() -> new ResourceNotFoundException("TOPIC_NOT_FOUND", "Topic not found"));
                objective = topic.getLearningObjective();
            }
            case SUBTOPIC -> {
                subtopic = subtopicRepository.findById(req.conceptId())
                        .orElseThrow(() -> new ResourceNotFoundException("SUBTOPIC_NOT_FOUND", "Subtopic not found"));
                objective = subtopic.getLearningObjective();
            }
            default -> throw new IllegalArgumentException("Unsupported granularity");
        }

        LearningResource curated = req.curatedResourceId() != null
                ? curatedResourceRepository.findById(req.curatedResourceId())
                .orElseThrow(() -> new ResourceNotFoundException("RESOURCE_NOT_FOUND", "Curated resource not found"))
                : null;
        DiscoveredResource discovered = req.discoveredResourceId() != null
                ? discoveredResourceRepository.findById(req.discoveredResourceId())
                .orElseThrow(() -> new ResourceNotFoundException("RESOURCE_NOT_FOUND", "Discovered resource not found"))
                : null;

        StudentCompetencyProfile profile = findActiveProfile(userId, req.granularity(), req.conceptId());
        LearningStrategy strategy = req.selectedStrategy() != null ? req.selectedStrategy() : LearningStrategy.FOUNDATIONAL_CONCEPT;
        int avail = req.availableMinutes() != null ? req.availableMinutes() : 30;

        LearningSession session = LearningSession.builder()
                .user(user)
                .role(role)
                .granularity(req.granularity())
                .skill(skill)
                .topic(topic)
                .subtopic(subtopic)
                .clientRequestId(req.clientRequestId())
                .selectedStrategy(strategy)
                .strategyAlgorithmVersion(AdaptiveStrategyEngine.ALGORITHM_VERSION)
                .strategyExplanation("Student initiated " + strategy.name().replace('_', ' ').toLowerCase() + " learning session.")
                .learningObjective(objective)
                .curatedResource(curated)
                .discoveredResource(discovered)
                .resourceTitleSnapshot(curated != null ? curated.getTitle() : (discovered != null ? discovered.getTitle() : null))
                .resourceUrlSnapshot(curated != null ? curated.getUrl() : (discovered != null ? discovered.getCanonicalUrl() : null))
                .resourceProviderSnapshot(curated != null ? curated.getProvider() : (discovered != null ? discovered.getAttributionText() : null))
                .availableMinutes(avail)
                .status(LearningSessionStatus.IN_PROGRESS)
                .beforeProficiency(profile != null ? profile.getProficiencyScore() : null)
                .beforeEvidenceStatus(profile != null ? profile.getEvidenceStatus() : EvidenceStatus.UNKNOWN)
                .build();

        return toSessionResponse(sessionRepository.save(session));
    }

    @Transactional
    public LearningSessionResponse updateSession(UUID userId, UUID sessionId, UpdateLearningSessionRequest req) {
        LearningSession session = sessionRepository.findByIdAndUserIdForUpdate(sessionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("LEARNING_SESSION_NOT_FOUND", "Learning session not found"));

        if (session.getStatus() == req.status() && req.linkedReassessmentPlanId() == null) {
            return toSessionResponse(session);
        }
        if ((session.getStatus() == LearningSessionStatus.COMPLETED || session.getStatus() == LearningSessionStatus.SKIPPED)
                && req.status() != session.getStatus()) {
            throw new ConflictException("INVALID_SESSION_TRANSITION", "Completed or skipped learning sessions cannot transition back.");
        }

        session.updateProgress(req.status(), req.reportedMinutes(), req.practiceNotes());
        if (req.linkedReassessmentPlanId() != null) {
            ReassessmentPlan plan = reassessmentPlanRepository.findByIdAndUserId(req.linkedReassessmentPlanId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("REASSESSMENT_PLAN_NOT_FOUND", "Reassessment plan not found"));
            session.linkReassessmentPlan(plan);
        }
        return toSessionResponse(sessionRepository.save(session));
    }

    @Transactional(readOnly = true)
    public Page<LearningSessionResponse> listSessions(UUID userId, int page, int size) {
        return sessionRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, Math.min(50, Math.max(1, size))))
                .map(this::toSessionResponse);
    }

    @Transactional(readOnly = true)
    public LearningSessionResponse getSession(UUID userId, UUID sessionId) {
        return sessionRepository.findByIdAndUserId(sessionId, userId)
                .map(this::toSessionResponse)
                .orElseThrow(() -> new ResourceNotFoundException("LEARNING_SESSION_NOT_FOUND", "Learning session not found"));
    }

    @Transactional
    public ResourceFeedbackResponse submitFeedback(UUID userId, SubmitResourceFeedbackRequest req) {
        if ((req.curatedResourceId() == null) == (req.discoveredResourceId() == null)) {
            throw new IllegalArgumentException("Exactly one of curatedResourceId or discoveredResourceId must be provided");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found"));

        Skill skill = req.granularity() == ConceptGranularity.SKILL
                ? skillRepository.findById(req.conceptId()).orElseThrow(() -> new ResourceNotFoundException("SKILL_NOT_FOUND", "Skill not found"))
                : null;
        SkillTopic topic = req.granularity() == ConceptGranularity.TOPIC
                ? topicRepository.findById(req.conceptId()).orElseThrow(() -> new ResourceNotFoundException("TOPIC_NOT_FOUND", "Topic not found"))
                : null;
        SkillSubtopic subtopic = req.granularity() == ConceptGranularity.SUBTOPIC
                ? subtopicRepository.findById(req.conceptId()).orElseThrow(() -> new ResourceNotFoundException("SUBTOPIC_NOT_FOUND", "Subtopic not found"))
                : null;

        Optional<ResourceFeedback> existing = req.curatedResourceId() != null
                ? feedbackRepository.findByUserIdAndCuratedResourceIdAndActiveTrue(userId, req.curatedResourceId())
                : feedbackRepository.findByUserIdAndDiscoveredResourceIdAndActiveTrue(userId, req.discoveredResourceId());

        if (existing.isPresent()) {
            ResourceFeedback fb = existing.get();
            fb.revise(req.rating(), req.comment(), true);
            return toFeedbackResponse(feedbackRepository.save(fb));
        }

        LearningResource curated = req.curatedResourceId() != null
                ? curatedResourceRepository.findById(req.curatedResourceId())
                .orElseThrow(() -> new ResourceNotFoundException("RESOURCE_NOT_FOUND", "Curated resource not found"))
                : null;
        DiscoveredResource discovered = req.discoveredResourceId() != null
                ? discoveredResourceRepository.findById(req.discoveredResourceId())
                .orElseThrow(() -> new ResourceNotFoundException("RESOURCE_NOT_FOUND", "Discovered resource not found"))
                : null;

        ResourceFeedback created = ResourceFeedback.builder()
                .user(user)
                .granularity(req.granularity())
                .skill(skill)
                .topic(topic)
                .subtopic(subtopic)
                .curatedResource(curated)
                .discoveredResource(discovered)
                .rating(req.rating())
                .comment(req.comment())
                .active(true)
                .build();
        return toFeedbackResponse(feedbackRepository.save(created));
    }

    @Transactional(readOnly = true)
    public AdaptiveTutorPromptResponse generateTutorPrompt(UUID userId, UUID sessionId) {
        LearningSession session = sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("LEARNING_SESSION_NOT_FOUND", "Learning session not found"));
        String roleName = session.getRole() != null ? session.getRole().getName() : "Software Engineering";
        String parentSkillName = switch (session.getGranularity()) {
            case SKILL -> session.getSkill().getName();
            case TOPIC -> session.getTopic().getSkill().getName();
            case SUBTOPIC -> session.getSubtopic().getSkill().getName();
        };
        int priorSessions = (int) sessionRepository.findTop20ByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(s -> s.getGranularity() == session.getGranularity()
                        && s.conceptId().equals(session.conceptId())
                        && s.getStatus() == LearningSessionStatus.COMPLETED)
                .count();

        String prompt = learningPromptService.buildAdaptivePrompt(
                roleName,
                session.conceptName(),
                parentSkillName,
                session.getLearningObjective(),
                session.getSelectedStrategy().name(),
                session.getStrategyExplanation(),
                session.getBeforeEvidenceStatus() != null ? session.getBeforeEvidenceStatus() : EvidenceStatus.UNKNOWN,
                session.getBeforeProficiency(),
                List.of(),
                List.of(),
                priorSessions,
                session.getAvailableMinutes()
        );
        return new AdaptiveTutorPromptResponse(
                session.getId(),
                session.conceptName(),
                session.getSelectedStrategy(),
                prompt,
                LearningPromptService.PROMPT_DISCLAIMER
        );
    }

    /**
     * Records one completed learning-reassessment cycle atomically when a targeted reassessment
     * attempt finishes. Never called from GET endpoints.
     */
    @Transactional
    public void recordReassessmentCycleOutcome(UUID userId, ReassessmentPlan plan, List<ReassessmentPlanTarget> targets) {
        if (!adaptiveLearningEnabled || plan == null
                || strategyHistoryRepository.existsByUserIdAndSourceReassessmentPlanId(userId, plan.getId())) {
            return;
        }
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return;
        }
        List<LearningSession> linked = new ArrayList<>(sessionRepository.findByUserIdAndLinkedReassessmentPlanId(userId, plan.getId()));
        List<LearningSession> recentSessions = sessionRepository.findTop20ByUserIdOrderByCreatedAtDesc(userId);
        List<AdaptiveStrategyHistory> existingHistory = strategyHistoryRepository.findByUserIdOrderByCreatedAtDesc(userId);

        for (ReassessmentPlanTarget t : targets) {
            boolean comparable = t.getBeforeEvidenceStatus() == EvidenceStatus.MEASURED
                    && t.getAfterEvidenceStatus() == EvidenceStatus.MEASURED
                    && t.getBeforeProficiency() != null
                    && t.getAfterProficiency() != null;
            boolean improved = comparable
                    && t.getAfterProficiency().subtract(t.getBeforeProficiency()).compareTo(BigDecimal.valueOf(5.00)) >= 0;
            String reasonCode = !comparable
                    ? "INCOMPARABLE_OR_INSUFFICIENT_EVIDENCE"
                    : (improved ? "COMPARABLE_IMPROVEMENT_RECORDED" : "STALLED_COMPARABLE_CYCLE");

            // Auto-link most recent unlinked COMPLETED session for this concept if none explicitly linked
            boolean hasExplicitLink = linked.stream()
                    .anyMatch(ls -> ls.getGranularity() == t.getGranularity() && ls.conceptId().equals(t.conceptId()));
            if (!hasExplicitLink) {
                recentSessions.stream()
                        .filter(ls -> ls.getLinkedReassessmentPlan() == null
                                && ls.getStatus() == LearningSessionStatus.COMPLETED
                                && ls.getCompletedAt() != null
                                && (plan.getStartedAt() == null || !ls.getCompletedAt().isAfter(plan.getStartedAt()))
                                && ls.getGranularity() == t.getGranularity()
                                && ls.conceptId().equals(t.conceptId()))
                        .findFirst()
                        .ifPresent(ls -> {
                            ls.linkReassessmentPlan(plan);
                            linked.add(ls);
                        });
            }

            int prevCycles = (int) existingHistory.stream()
                    .filter(h -> h.getGranularity() == t.getGranularity() && h.conceptId().equals(t.conceptId()))
                    .count();
            LearningStrategy usedStrategy = linked.stream()
                    .filter(ls -> ls.getGranularity() == t.getGranularity() && ls.conceptId().equals(t.conceptId()))
                    .map(LearningSession::getSelectedStrategy)
                    .findFirst()
                    .orElseGet(() -> existingHistory.stream()
                            .filter(h -> h.getGranularity() == t.getGranularity() && h.conceptId().equals(t.conceptId()))
                            .map(AdaptiveStrategyHistory::getSelectedStrategy)
                            .findFirst()
                            .orElse(LearningStrategy.FOUNDATIONAL_CONCEPT));

            // Select next adapted strategy deterministically for persisted outcome clarity
            int unsuccessfulCycles = (int) existingHistory.stream()
                    .filter(h -> h.getGranularity() == t.getGranularity()
                            && h.conceptId().equals(t.conceptId())
                            && "STALLED_COMPARABLE_CYCLE".equals(h.getAdaptationReasonCode()))
                    .count() + ("STALLED_COMPARABLE_CYCLE".equals(reasonCode) ? 1 : 0);

            AdaptiveStrategyEngine.StrategyDecision nextDecision = strategyEngine.selectStrategy(
                    new AdaptiveStrategyEngine.StrategyContext(
                            comparable && !improved
                                    ? com.evolvia.backend.diagnostic.entity.DiagnosticCategory.DEMONSTRATED_WEAKNESS
                                    : com.evolvia.backend.diagnostic.entity.DiagnosticCategory.MEETS_TARGET,
                            t.getAfterEvidenceStatus() != null ? t.getAfterEvidenceStatus() : EvidenceStatus.UNKNOWN,
                            t.getAfterProficiency(),
                            BigDecimal.valueOf(70),
                            com.evolvia.backend.competency.entity.CompetencyTrend.STABLE,
                            false,
                            false,
                            List.of(),
                            null,
                            30,
                            usedStrategy,
                            "STALLED_COMPARABLE_CYCLE".equals(reasonCode),
                            "STALLED_COMPARABLE_CYCLE".equals(reasonCode) ? 1 : 0,
                            unsuccessfulCycles,
                            1
                    )
            );

            for (LearningSession ls : linked) {
                if (ls.getGranularity() == t.getGranularity() && ls.conceptId().equals(t.conceptId())) {
                    ls.recordOutcome(t.getAfterProficiency(), t.getAfterEvidenceStatus(), nextDecision.reasonCode());
                    sessionRepository.save(ls);
                }
            }

            AdaptiveStrategyHistory entry = AdaptiveStrategyHistory.builder()
                    .user(user)
                    .role(plan.getRole())
                    .granularity(t.getGranularity())
                    .skill(t.getSkill())
                    .topic(t.getTopic())
                    .subtopic(t.getSubtopic())
                    .algorithmVersion(AdaptiveStrategyEngine.ALGORITHM_VERSION)
                    .selectedStrategy(nextDecision.selectedStrategy())
                    .previousStrategy(usedStrategy)
                    .adaptationReasonCode(reasonCode)
                    .reasonParams(Map.of(
                            "improved", improved,
                            "comparable", comparable,
                            "explanation", nextDecision.explanation(),
                            "before", t.getBeforeProficiency() != null ? t.getBeforeProficiency() : "UNKNOWN",
                            "after", t.getAfterProficiency() != null ? t.getAfterProficiency() : "UNKNOWN"
                    ))
                    .cycleNumber(prevCycles + 1)
                    .sourceReassessmentPlan(plan)
                    .build();
            strategyHistoryRepository.save(entry);
        }
    }

    private List<ResourceDiscoveryProvider.DiscoveredCandidate> gatherResources(WeaknessItemDto item, boolean includeExternal) {
        List<ResourceDiscoveryProvider.DiscoveredCandidate> out = new ArrayList<>();
        UUID skillId = item.granularity() == ConceptGranularity.SKILL ? item.conceptId() : item.parentSkillId();
        UUID topicId = item.granularity() == ConceptGranularity.TOPIC ? item.conceptId() : null;
        UUID subtopicId = item.granularity() == ConceptGranularity.SUBTOPIC ? item.conceptId() : null;

        ResourceDiscoveryProvider.DiscoveryQuery q = new ResourceDiscoveryProvider.DiscoveryQuery(
                skillId,
                item.parentSkillName() != null ? item.parentSkillName() : item.conceptName(),
                topicId,
                item.granularity() == ConceptGranularity.TOPIC ? item.conceptName() : null,
                subtopicId,
                item.granularity() == ConceptGranularity.SUBTOPIC ? item.conceptName() : null,
                item.conceptName()
        );

        // 1. Always-available Curated + PostgreSQL cached discovered resources (instant)
        for (ResourceDiscoveryProvider provider : discoveryProviders) {
            if (provider.providerCode() == ProviderCode.CURATED && provider.isEnabled()) {
                out.addAll(provider.discover(q));
            }
        }
        Instant now = Instant.now();
        List<DiscoveredResourceConcept> cached = discoveredConceptRepository.findActiveForConcept(
                item.granularity(), item.conceptId(), now);
        for (DiscoveredResourceConcept drc : cached) {
            DiscoveredResource dr = drc.getDiscoveredResource();
            out.add(new ResourceDiscoveryProvider.DiscoveredCandidate(
                    null, dr.getId(), dr.getProviderCode(), dr.getExternalId(),
                    dr.getTitle(), dr.getSummary(), dr.getCanonicalUrl(), dr.getResourceType(),
                    dr.getDifficulty(), dr.getEstimatedMinutes(), dr.isMetadataVerified(),
                    dr.getAttributionText(), dr.getLicenseName(), drc.getRelevanceScore().doubleValue()
            ));
        }

        // 2. Bounded asynchronous external discovery when cache is empty and requested
        if (includeExternal && cached.isEmpty()) {
            List<CompletableFuture<List<ResourceDiscoveryProvider.DiscoveredCandidate>>> futures = new ArrayList<>();
            for (ResourceDiscoveryProvider provider : discoveryProviders) {
                if (provider.providerCode() != ProviderCode.CURATED && provider.isEnabled()) {
                    futures.add(CompletableFuture.supplyAsync(() -> provider.discover(q), discoveryPool));
                }
            }
            if (!futures.isEmpty()) {
                try {
                    CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                            .orTimeout(DISCOVERY_DEADLINE_MS, TimeUnit.MILLISECONDS)
                            .join();
                } catch (Exception ignored) {
                    // Graceful degradation under deadline/timeouts
                }
                for (CompletableFuture<List<ResourceDiscoveryProvider.DiscoveredCandidate>> f : futures) {
                    if (f.isDone() && !f.isCompletedExceptionally()) {
                        List<ResourceDiscoveryProvider.DiscoveredCandidate> fetched = f.join();
                        persistDiscoveredCandidates(fetched, item);
                        out.addAll(fetched);
                    }
                }
            }
        }
        return out;
    }

    private void persistDiscoveredCandidates(List<ResourceDiscoveryProvider.DiscoveredCandidate> fetched, WeaknessItemDto item) {
        Instant now = Instant.now();
        Instant expires = now.plusSeconds(CACHE_TTL_SECONDS);
        for (ResourceDiscoveryProvider.DiscoveredCandidate c : fetched) {
            if (!urlValidator.isSafeUrl(c.canonicalUrl(), false)) continue;
            String canonical = urlValidator.validateAndCanonicalize(c.canonicalUrl(), false);
            String hash = urlValidator.sha256(canonical);
            DiscoveredResource dr = discoveredResourceRepository.findByCanonicalUrlHash(hash)
                    .orElseGet(() -> discoveredResourceRepository.save(DiscoveredResource.builder()
                            .canonicalUrlHash(hash)
                            .canonicalUrl(canonical)
                            .providerCode(c.providerCode())
                            .externalId(c.externalId())
                            .title(c.title())
                            .summary(c.summary())
                            .resourceType(c.resourceType())
                            .difficulty(c.difficulty())
                            .estimatedMinutes(c.estimatedMinutes())
                            .metadataVerified(c.metadataVerified())
                            .attributionText(c.attributionText())
                            .licenseName(c.licenseName())
                            .active(true)
                            .fetchedAt(now)
                            .expiresAt(expires)
                            .build()));

            boolean alreadyMapped = discoveredConceptRepository
                    .findActiveForConcept(item.granularity(), item.conceptId(), now)
                    .stream()
                    .anyMatch(drc -> drc.getDiscoveredResource().getId().equals(dr.getId()));
            if (!alreadyMapped) {
                Skill s = item.granularity() == ConceptGranularity.SKILL ? skillRepository.findById(item.conceptId()).orElse(null) : null;
                SkillTopic t = item.granularity() == ConceptGranularity.TOPIC ? topicRepository.findById(item.conceptId()).orElse(null) : null;
                SkillSubtopic st = item.granularity() == ConceptGranularity.SUBTOPIC ? subtopicRepository.findById(item.conceptId()).orElse(null) : null;
                if (s != null || t != null || st != null) {
                    discoveredConceptRepository.save(DiscoveredResourceConcept.builder()
                            .discoveredResource(dr)
                            .granularity(item.granularity())
                            .skill(s)
                            .topic(t)
                            .subtopic(st)
                            .relevanceScore(BigDecimal.valueOf(c.conceptMatchScore()))
                            .build());
                }
            }
        }
    }

    private AdaptiveStrategyEngine.StrategyContext buildStrategyContext(
            WeaknessItemDto item,
            String preferredFormat,
            int availableMinutes,
            List<AdaptiveStrategyHistory> history,
            List<LearningSession> recentSessions) {

        List<AdaptiveStrategyHistory> conceptHistory = history.stream()
                .filter(h -> h.getGranularity() == item.granularity() && h.conceptId().equals(item.conceptId()))
                .toList();

        LearningStrategy lastUsed = conceptHistory.isEmpty() ? null : conceptHistory.get(0).getSelectedStrategy();
        boolean lastStalled = !conceptHistory.isEmpty()
                && "STALLED_COMPARABLE_CYCLE".equals(conceptHistory.get(0).getAdaptationReasonCode());
        int unsuccessfulCycles = (int) conceptHistory.stream()
                .filter(h -> "STALLED_COMPARABLE_CYCLE".equals(h.getAdaptationReasonCode()))
                .count();
        int priorNonImprovingOfLast = lastUsed == null ? 0 : (int) conceptHistory.stream()
                .filter(h -> h.getSelectedStrategy() == lastUsed
                        && "STALLED_COMPARABLE_CYCLE".equals(h.getAdaptationReasonCode()))
                .count();
        int completedSessions = (int) recentSessions.stream()
                .filter(ls -> ls.getGranularity() == item.granularity()
                        && ls.conceptId().equals(item.conceptId())
                        && ls.getStatus() == LearningSessionStatus.COMPLETED)
                .count();

        boolean hasWeakReqPrereq = item.blockingPrerequisiteName() != null;
        return new AdaptiveStrategyEngine.StrategyContext(
                item.diagnosticCategory(),
                item.evidenceStatus(),
                item.proficiencyScore(),
                item.targetScore(),
                item.trend(),
                hasWeakReqPrereq,
                hasWeakReqPrereq && unsuccessfulCycles >= 2,
                item.possibleMisconceptions(),
                preferredFormat,
                availableMinutes,
                lastUsed,
                lastStalled,
                priorNonImprovingOfLast,
                unsuccessfulCycles,
                completedSessions
        );
    }

    private String resolveNextAction(WeaknessItemDto item, AdaptiveStrategyEngine.StrategyDecision decision, boolean reassessmentRecommended) {
        if (decision.consolidationBreakRecommended()) {
            return "CONSOLIDATION_BREAK";
        }
        if (item.evidenceStatus() != EvidenceStatus.MEASURED) {
            return "DIAGNOSTIC_ASSESSMENT";
        }
        if (reassessmentRecommended) {
            return "LEARN_THEN_TARGETED_REASSESSMENT";
        }
        return "PRACTICE_AND_TUTOR_PROMPT";
    }

    private Map<ProviderCode, String> buildProviderStatuses() {
        Map<ProviderCode, String> statuses = new EnumMap<>(ProviderCode.class);
        for (ResourceDiscoveryProvider p : discoveryProviders) {
            if (!p.isEnabled()) {
                statuses.put(p.providerCode(), "DISABLED_NO_KEY");
            } else if (quotaService.isCircuitOpen(p.providerCode())) {
                statuses.put(p.providerCode(), "DEGRADED_CIRCUIT_OPEN");
            } else {
                statuses.put(p.providerCode(), "ACTIVE");
            }
        }
        return statuses;
    }

    private StudentCompetencyProfile findActiveProfile(UUID userId, ConceptGranularity g, UUID conceptId) {
        String ver = competencyProperties.getAlgorithmVersion();
        return competencyProfileRepository.findByUserIdAndAlgorithmVersionAndIsActiveTrue(userId, ver).stream()
                .filter(p -> p.getGranularity() == g && p.conceptId().equals(conceptId))
                .findFirst()
                .orElse(null);
    }

    private LearningSessionResponse toSessionResponse(LearningSession ls) {
        return new LearningSessionResponse(
                ls.getId(),
                ls.getRole() != null ? ls.getRole().getId() : null,
                ls.getGranularity(),
                ls.conceptId(),
                ls.conceptName(),
                ls.getSelectedStrategy(),
                ls.getStrategyAlgorithmVersion(),
                ls.getStrategyExplanation(),
                ls.getLearningObjective(),
                ls.getCuratedResource() != null ? ls.getCuratedResource().getId() : null,
                ls.getDiscoveredResource() != null ? ls.getDiscoveredResource().getId() : null,
                ls.getResourceTitleSnapshot(),
                ls.getResourceUrlSnapshot(),
                ls.getResourceProviderSnapshot(),
                ls.getAvailableMinutes(),
                ls.getReportedMinutes(),
                ls.getPracticeNotes(),
                ls.getStatus(),
                ls.getLinkedReassessmentPlan() != null ? ls.getLinkedReassessmentPlan().getId() : null,
                ls.getBeforeProficiency(),
                ls.getBeforeEvidenceStatus(),
                ls.getAfterProficiency(),
                ls.getAfterEvidenceStatus(),
                ls.getNextActionCode(),
                ls.getCreatedAt(),
                ls.getCompletedAt()
        );
    }

    private ResourceFeedbackResponse toFeedbackResponse(ResourceFeedback rf) {
        return new ResourceFeedbackResponse(
                rf.getId(),
                rf.getGranularity(),
                rf.conceptId(),
                rf.resourceId(),
                rf.getRating(),
                rf.getComment(),
                rf.isActive(),
                rf.getUpdatedAt()
        );
    }
}
