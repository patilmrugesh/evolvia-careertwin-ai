package com.evolvia.backend.diagnostic.service;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.entity.AssessmentAnswer;
import com.evolvia.backend.assessment.entity.Question;
import com.evolvia.backend.assessment.entity.QuestionOption;
import com.evolvia.backend.assessment.entity.QuestionReviewStatus;
import com.evolvia.backend.assessment.repository.AssessmentAnswerRepository;
import com.evolvia.backend.assessment.repository.QuestionRepository;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.RoleSkill;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.RoleSkillRepository;
import com.evolvia.backend.career.repository.SkillRepository;
import com.evolvia.backend.common.exception.ResourceNotFoundException;
import com.evolvia.backend.competency.config.CompetencyProperties;
import com.evolvia.backend.competency.entity.CompetencyTrend;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.entity.ProficiencyBand;
import com.evolvia.backend.competency.entity.StudentCompetencyProfile;
import com.evolvia.backend.competency.repository.QuestionInvalidationRepository;
import com.evolvia.backend.competency.repository.StudentCompetencyProfileRepository;
import com.evolvia.backend.diagnostic.dto.WeaknessItemDto;
import com.evolvia.backend.diagnostic.dto.WeaknessOverviewResponse;
import com.evolvia.backend.diagnostic.entity.DiagnosticAction;
import com.evolvia.backend.diagnostic.entity.DiagnosticCategory;
import com.evolvia.backend.diagnostic.entity.FreshnessStatus;
import com.evolvia.backend.taxonomy.entity.ConceptPrerequisite;
import com.evolvia.backend.taxonomy.entity.ConceptType;
import com.evolvia.backend.taxonomy.entity.PrerequisiteStrength;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.taxonomy.repository.ConceptPrerequisiteRepository;
import com.evolvia.backend.taxonomy.repository.SkillSubtopicRepository;
import com.evolvia.backend.taxonomy.repository.SkillTopicRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
 * Deterministic diagnostic and individual weakness detection engine ({@code WEAKNESS_V1}).
 *
 * <p>Enforces strict epistemic separation:
 * <ul>
 *   <li>{@code UNKNOWN} is classified as {@code UNASSESSED}, never zero proficiency or weakness.</li>
 *   <li>{@code INSUFFICIENT_EVIDENCE} is routed to diagnostic evidence collection, never demonstrated weakness.</li>
 *   <li>Only {@code MEASURED} concepts below target are classified as {@code DEMONSTRATED_WEAKNESS}.</li>
 *   <li>Consistency attention threshold {@code 0.75} matches {@code MasteryEstimationEngine}'s 0.00–1.00 scale.</li>
 *   <li>Misconception labels require {@code >= 2} distinct missed question groups sharing the same validated tag.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class WeaknessDetectionService {

    public static final String ALGORITHM_VERSION = "WEAKNESS_V1";
    public static final BigDecimal DEFAULT_TARGET_SCORE = new BigDecimal("70.00");
    public static final BigDecimal CONSISTENCY_ATTENTION_THRESHOLD = new BigDecimal("0.75");
    private static final int RECURRING_WINDOW_DAYS = 30;
    private static final int RECURRING_MAX_ATTEMPTS = 5;
    private static final int MAX_RECENT_INCORRECT_ROWS = 250;

    private final StudentCompetencyProfileRepository profileRepository;
    private final CompetencyProperties competencyProperties;
    private final SkillRepository skillRepository;
    private final SkillTopicRepository skillTopicRepository;
    private final SkillSubtopicRepository skillSubtopicRepository;
    private final CareerRoleRepository careerRoleRepository;
    private final RoleSkillRepository roleSkillRepository;
    private final ConceptPrerequisiteRepository prerequisiteRepository;
    private final QuestionRepository questionRepository;
    private final QuestionInvalidationRepository invalidationRepository;
    private final AssessmentAnswerRepository answerRepository;

    private record ConceptKey(ConceptGranularity granularity, UUID conceptId) {}

    private record FreshnessCounts(FreshnessStatus status, int unseen, int lowExposure, int saturated) {}

    @Transactional(readOnly = true)
    public WeaknessOverviewResponse analyzeUser(UUID userId, UUID roleId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));

        CareerRole role = resolveRole(roleId);
        Map<UUID, RoleSkill> roleSkillsBySkillId = new HashMap<>();
        if (role != null) {
            for (RoleSkill rs : roleSkillRepository.findByIdRoleIdOrderByWeightDescSkillIdAsc(role.getId())) {
                roleSkillsBySkillId.put(rs.getSkill().getId(), rs);
            }
        }

        List<Skill> skills = skillRepository.findAllByOrderByNameAsc();
        List<SkillTopic> topics = skillTopicRepository.findAll().stream()
                .filter(SkillTopic::isActive)
                .toList();
        List<SkillSubtopic> subtopics = skillSubtopicRepository.findAll().stream()
                .filter(SkillSubtopic::isActive)
                .toList();

        Map<UUID, Integer> topicCountBySkill = new HashMap<>();
        for (SkillTopic t : topics) {
            topicCountBySkill.merge(t.getSkill().getId(), 1, Integer::sum);
        }
        Map<UUID, Integer> subtopicCountBySkill = new HashMap<>();
        for (SkillSubtopic st : subtopics) {
            subtopicCountBySkill.merge(st.getSkill().getId(), 1, Integer::sum);
        }

        String competencyVersion = competencyProperties.getAlgorithmVersion();
        Map<ConceptKey, StudentCompetencyProfile> profilesByKey = new HashMap<>();
        for (StudentCompetencyProfile p : profileRepository.findByUserIdAndAlgorithmVersionAndIsActiveTrue(userId, competencyVersion)) {
            profilesByKey.put(new ConceptKey(p.getGranularity(), p.conceptId()), p);
        }

        // Load encounter counts and published active questions (excluding invalidated)
        Map<UUID, Integer> encountersByGroup = new HashMap<>();
        for (QuestionRepository.QuestionGroupEncounterCount ec : questionRepository.findGroupEncounterCountsForUser(userId)) {
            encountersByGroup.put(ec.getQuestionGroupId(), (int) ec.getEncounterCount());
        }
        Set<UUID> invalidatedIds = invalidationRepository.findAllInvalidatedQuestionIds();
        List<Question> published = questionRepository
                .findByActiveTrueAndReviewStatusOrderBySkillIdAscIdAsc(QuestionReviewStatus.PUBLISHED)
                .stream()
                .filter(q -> !invalidatedIds.contains(q.getId()))
                .toList();

        Map<ConceptKey, List<Question>> questionsByConcept = indexQuestionsByConcept(published);

        // Load bounded recurring incorrect groups & misconception evidence
        Map<ConceptKey, Set<UUID>> missedGroupsByConcept = new HashMap<>();
        Map<ConceptKey, Map<String, Set<UUID>>> misconceptionGroupsByConcept = new HashMap<>();
        collectRecentMistakes(userId, missedGroupsByConcept, misconceptionGroupsByConcept);

        // Build prerequisite graph maps (REQUIRED edges only)
        List<ConceptPrerequisite> allPrereqs = prerequisiteRepository.findAllWithConcepts();
        Map<ConceptKey, List<ConceptKey>> dependentsByPrereq = new HashMap<>();
        Map<ConceptKey, List<String>> blockerNamesByTarget = new HashMap<>();
        for (ConceptPrerequisite cp : allPrereqs) {
            if (cp.getStrength() != PrerequisiteStrength.REQUIRED) {
                continue;
            }
            ConceptKey prereqKey = toConceptKey(cp.getPrerequisiteType(), cp.getPrerequisiteSkill(), cp.getPrerequisiteTopic(), cp.getPrerequisiteSubtopic());
            ConceptKey targetKey = toConceptKey(cp.getTargetType(), cp.getTargetSkill(), cp.getTargetTopic(), cp.getTargetSubtopic());
            if (prereqKey != null && targetKey != null) {
                dependentsByPrereq.computeIfAbsent(prereqKey, ignored -> new ArrayList<>()).add(targetKey);
                String prereqName = conceptName(cp.getPrerequisiteType(), cp.getPrerequisiteSkill(), cp.getPrerequisiteTopic(), cp.getPrerequisiteSubtopic());
                if (prereqName != null) {
                    blockerNamesByTarget.computeIfAbsent(targetKey, ignored -> new ArrayList<>()).add(prereqName);
                }
            }
        }

        // Pre-pass: identify which concepts are weak/unmet so blockedDownstreamCount reflects actual downstream impact
        Set<ConceptKey> unmetOrWeakConcepts = new HashSet<>();
        for (Skill s : skills) {
            checkIfUnmet(new ConceptKey(ConceptGranularity.SKILL, s.getId()), s.getId(), roleSkillsBySkillId, profilesByKey, unmetOrWeakConcepts);
        }
        for (SkillTopic t : topics) {
            checkIfUnmet(new ConceptKey(ConceptGranularity.TOPIC, t.getId()), t.getSkill().getId(), roleSkillsBySkillId, profilesByKey, unmetOrWeakConcepts);
        }
        for (SkillSubtopic st : subtopics) {
            checkIfUnmet(new ConceptKey(ConceptGranularity.SUBTOPIC, st.getId()), st.getSkill().getId(), roleSkillsBySkillId, profilesByKey, unmetOrWeakConcepts);
        }

        List<WeaknessItemDto> allEvaluated = new ArrayList<>();
        for (Skill s : skills) {
            RoleSkill rs = roleSkillsBySkillId.get(s.getId());
            BigDecimal target = rs != null ? rs.getRequiredLevel() : DEFAULT_TARGET_SCORE;
            double inheritedWeight = rs != null ? rs.getWeight().doubleValue() : 0.0;
            allEvaluated.add(evaluateConcept(
                    new ConceptKey(ConceptGranularity.SKILL, s.getId()), s.getName(), s.getId(), s.getName(),
                    target, inheritedWeight, profilesByKey, questionsByConcept, encountersByGroup,
                    missedGroupsByConcept, misconceptionGroupsByConcept, dependentsByPrereq, blockerNamesByTarget, unmetOrWeakConcepts
            ));
        }
        for (SkillTopic t : topics) {
            RoleSkill rs = roleSkillsBySkillId.get(t.getSkill().getId());
            BigDecimal target = rs != null ? rs.getRequiredLevel() : DEFAULT_TARGET_SCORE;
            int divisor = Math.max(1, topicCountBySkill.getOrDefault(t.getSkill().getId(), 1));
            double inheritedWeight = rs != null ? rs.getWeight().doubleValue() / divisor : 0.0;
            allEvaluated.add(evaluateConcept(
                    new ConceptKey(ConceptGranularity.TOPIC, t.getId()), t.getName(), t.getSkill().getId(), t.getSkill().getName(),
                    target, inheritedWeight, profilesByKey, questionsByConcept, encountersByGroup,
                    missedGroupsByConcept, misconceptionGroupsByConcept, dependentsByPrereq, blockerNamesByTarget, unmetOrWeakConcepts
            ));
        }
        for (SkillSubtopic st : subtopics) {
            RoleSkill rs = roleSkillsBySkillId.get(st.getSkill().getId());
            BigDecimal target = rs != null ? rs.getRequiredLevel() : DEFAULT_TARGET_SCORE;
            int divisor = Math.max(1, subtopicCountBySkill.getOrDefault(st.getSkill().getId(), 1));
            double inheritedWeight = rs != null ? rs.getWeight().doubleValue() / divisor : 0.0;
            allEvaluated.add(evaluateConcept(
                    new ConceptKey(ConceptGranularity.SUBTOPIC, st.getId()), st.getName(), st.getSkill().getId(), st.getSkill().getName(),
                    target, inheritedWeight, profilesByKey, questionsByConcept, encountersByGroup,
                    missedGroupsByConcept, misconceptionGroupsByConcept, dependentsByPrereq, blockerNamesByTarget, unmetOrWeakConcepts
            ));
        }

        int weakCount = 0;
        int insufficientCount = 0;
        int unassessedCount = 0;
        List<WeaknessItemDto> weaknessList = new ArrayList<>();
        List<WeaknessItemDto> diagnosticList = new ArrayList<>();

        for (WeaknessItemDto item : allEvaluated) {
            switch (item.diagnosticCategory()) {
                case DEMONSTRATED_WEAKNESS -> {
                    weakCount++;
                    weaknessList.add(item);
                }
                case DECLINING_PERFORMANCE, INCONSISTENT_PERFORMANCE -> weaknessList.add(item);
                case INSUFFICIENT_EVIDENCE -> {
                    insufficientCount++;
                    diagnosticList.add(item);
                }
                case UNASSESSED -> {
                    unassessedCount++;
                    diagnosticList.add(item);
                }
                default -> { }
            }
        }

        Comparator<WeaknessItemDto> weaknessOrder = Comparator
                .comparing(WeaknessItemDto::priorityScore, Comparator.reverseOrder())
                .thenComparingInt(i -> granularityRank(i.granularity()))
                .thenComparing(WeaknessItemDto::conceptId);
        weaknessList.sort(weaknessOrder);

        Comparator<WeaknessItemDto> diagnosticOrder = Comparator
                .comparing(WeaknessItemDto::diagnosticNeedScore, Comparator.reverseOrder())
                .thenComparingInt(i -> granularityRank(i.granularity()))
                .thenComparing(WeaknessItemDto::conceptId);
        diagnosticList.sort(diagnosticOrder);

        int fromIndex = Math.min(safePage * safeSize, weaknessList.size());
        int toIndex = Math.min(fromIndex + safeSize, weaknessList.size());
        List<WeaknessItemDto> pagedWeaknesses = weaknessList.subList(fromIndex, toIndex);

        int diagToIndex = Math.min(safeSize, diagnosticList.size());
        List<WeaknessItemDto> topDiagnosticNeeds = diagnosticList.subList(0, diagToIndex);

        return new WeaknessOverviewResponse(
                ALGORITHM_VERSION,
                role != null ? role.getId() : null,
                role != null ? role.getName() : null,
                weakCount,
                insufficientCount,
                unassessedCount,
                safePage,
                safeSize,
                weaknessList.size(),
                pagedWeaknesses,
                topDiagnosticNeeds
        );
    }

    private WeaknessItemDto evaluateConcept(
            ConceptKey key,
            String conceptName,
            UUID parentSkillId,
            String parentSkillName,
            BigDecimal targetScore,
            double inheritedCareerWeight,
            Map<ConceptKey, StudentCompetencyProfile> profilesByKey,
            Map<ConceptKey, List<Question>> questionsByConcept,
            Map<UUID, Integer> encountersByGroup,
            Map<ConceptKey, Set<UUID>> missedGroupsByConcept,
            Map<ConceptKey, Map<String, Set<UUID>>> misconceptionGroupsByConcept,
            Map<ConceptKey, List<ConceptKey>> dependentsByPrereq,
            Map<ConceptKey, List<String>> blockerNamesByTarget,
            Set<ConceptKey> unmetOrWeakConcepts) {

        StudentCompetencyProfile profile = profilesByKey.get(key);
        EvidenceStatus evidenceStatus = profile != null ? profile.getEvidenceStatus() : EvidenceStatus.UNKNOWN;
        BigDecimal proficiency = profile != null ? profile.getProficiencyScore() : null;
        ProficiencyBand band = profile != null ? profile.getProficiencyBand() : ProficiencyBand.UNVERIFIED;
        CompetencyTrend trend = profile != null ? profile.getTrend() : CompetencyTrend.INSUFFICIENT_HISTORY;
        BigDecimal consistency = profile != null ? profile.getConsistencyScore() : null;

        boolean decliningFlag = evidenceStatus == EvidenceStatus.MEASURED && trend == CompetencyTrend.DECLINING;
        boolean inconsistentFlag = evidenceStatus == EvidenceStatus.MEASURED
                && consistency != null
                && consistency.compareTo(CONSISTENCY_ATTENTION_THRESHOLD) < 0;

        DiagnosticCategory category;
        if (evidenceStatus == EvidenceStatus.UNKNOWN || profile == null || profile.getTotalAnswers() == 0) {
            category = DiagnosticCategory.UNASSESSED;
        } else if (evidenceStatus == EvidenceStatus.INSUFFICIENT_EVIDENCE) {
            category = DiagnosticCategory.INSUFFICIENT_EVIDENCE;
        } else if (proficiency != null && proficiency.compareTo(targetScore) < 0) {
            category = DiagnosticCategory.DEMONSTRATED_WEAKNESS;
        } else if (decliningFlag) {
            category = DiagnosticCategory.DECLINING_PERFORMANCE;
        } else if (inconsistentFlag) {
            category = DiagnosticCategory.INCONSISTENT_PERFORMANCE;
        } else if (band == ProficiencyBand.STRONG_KNOWLEDGE) {
            category = DiagnosticCategory.STRONG_KNOWLEDGE;
        } else {
            category = DiagnosticCategory.MEETS_TARGET;
        }

        FreshnessCounts freshness = computeFreshness(key.granularity(), questionsByConcept.getOrDefault(key, List.of()), encountersByGroup);
        int recurringMissed = missedGroupsByConcept.getOrDefault(key, Set.of()).size();

        int blockedDownstream = 0;
        for (ConceptKey dep : dependentsByPrereq.getOrDefault(key, List.of())) {
            if (unmetOrWeakConcepts.contains(dep)) {
                blockedDownstream++;
            }
        }

        List<String> misconceptions = new ArrayList<>();
        Map<String, Set<UUID>> tagMap = misconceptionGroupsByConcept.getOrDefault(key, Map.of());
        tagMap.entrySet().stream()
                .filter(e -> e.getValue().size() >= 2)
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> misconceptions.add("Possible misconception: " + e.getKey() + " (" + e.getValue().size() + " independent questions)"));

        String blockingPrereqName = null;
        List<String> prereqNames = blockerNamesByTarget.getOrDefault(key, List.of());
        if (!prereqNames.isEmpty()) {
            blockingPrereqName = prereqNames.get(0);
        }

        // Priority score applies ONLY to MEASURED weaknesses/declining/inconsistent concepts (never UNKNOWN / INSUFFICIENT_EVIDENCE)
        BigDecimal priorityScore = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal diagnosticNeedScore = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        double careerMultiplier = 1.0 + (inheritedCareerWeight / 100.0);
        if (category == DiagnosticCategory.DEMONSTRATED_WEAKNESS
                || category == DiagnosticCategory.DECLINING_PERFORMANCE
                || category == DiagnosticCategory.INCONSISTENT_PERFORMANCE) {
            double deficit = (category == DiagnosticCategory.DEMONSTRATED_WEAKNESS && proficiency != null)
                    ? Math.max(0.0, targetScore.doubleValue() - proficiency.doubleValue()) / 100.0
                    : (category == DiagnosticCategory.DECLINING_PERFORMANCE ? 0.15 : 0.10);
            double trendMult = decliningFlag ? 1.20 : (inconsistentFlag ? 1.10 : 1.00);
            double prereqMult = 1.0 + 0.15 * Math.min(3, blockedDownstream);
            double recurMult = 1.0 + 0.05 * Math.min(4, recurringMissed);
            double raw = 100.0 * deficit * careerMultiplier * trendMult * prereqMult * recurMult;
            priorityScore = BigDecimal.valueOf(raw).setScale(2, RoundingMode.HALF_UP);
        } else if (category == DiagnosticCategory.UNASSESSED || category == DiagnosticCategory.INSUFFICIENT_EVIDENCE) {
            double baseNeed = category == DiagnosticCategory.INSUFFICIENT_EVIDENCE ? 60.0 : 50.0;
            double rawNeed = baseNeed * careerMultiplier * (1.0 + 0.10 * Math.min(3, blockedDownstream));
            diagnosticNeedScore = BigDecimal.valueOf(rawNeed).setScale(2, RoundingMode.HALF_UP);
        }

        DiagnosticAction action = switch (category) {
            case UNASSESSED -> DiagnosticAction.DIAGNOSTIC_ASSESSMENT;
            case INSUFFICIENT_EVIDENCE -> DiagnosticAction.COLLECT_MORE_EVIDENCE;
            case DEMONSTRATED_WEAKNESS -> blockedDownstream == 0 && !prereqNames.isEmpty()
                    ? DiagnosticAction.PREREQUISITE_REVIEW
                    : DiagnosticAction.LEARN_AND_PRACTICE;
            case DECLINING_PERFORMANCE, INCONSISTENT_PERFORMANCE -> DiagnosticAction.TARGETED_REASSESSMENT;
            case MEETS_TARGET -> DiagnosticAction.NEXT_CONCEPT;
            case STRONG_KNOWLEDGE -> DiagnosticAction.MAINTENANCE;
        };

        String explanation = buildExplanation(category, conceptName, proficiency, targetScore, recurringMissed, blockedDownstream, freshness);

        return new WeaknessItemDto(
                key.conceptId(),
                conceptName,
                key.granularity(),
                parentSkillId,
                parentSkillName,
                category,
                decliningFlag,
                inconsistentFlag,
                priorityScore,
                diagnosticNeedScore,
                proficiency,
                targetScore,
                evidenceStatus,
                band,
                trend,
                consistency,
                recurringMissed,
                blockedDownstream,
                blockingPrereqName,
                misconceptions,
                freshness.status(),
                freshness.unseen(),
                freshness.lowExposure(),
                freshness.saturated(),
                action,
                explanation
        );
    }

    private FreshnessCounts computeFreshness(
            ConceptGranularity granularity,
            List<Question> candidates,
            Map<UUID, Integer> encountersByGroup) {
        int unseen = 0;
        int lowExposure = 0;
        int saturated = 0;
        Set<UUID> seenGroups = new HashSet<>();

        for (Question q : candidates) {
            UUID gid = q.getQuestionGroupId() != null ? q.getQuestionGroupId() : q.getId();
            if (!seenGroups.add(gid)) {
                continue;
            }
            int k = encountersByGroup.getOrDefault(gid, 0);
            if (k == 0) {
                unseen++;
            } else if (k <= 3) {
                lowExposure++;
            } else {
                saturated++;
            }
        }
        int eligible = unseen + lowExposure;
        int minNeeded = switch (granularity) {
            case SKILL -> 3;
            case TOPIC -> 2;
            case SUBTOPIC -> 1;
        };
        FreshnessStatus status;
        if (eligible == 0) {
            status = FreshnessStatus.BLOCKED_NO_FRESH_QUESTIONS;
        } else if (eligible < minNeeded) {
            status = FreshnessStatus.LIMITED_FRESH_QUESTIONS;
        } else {
            status = FreshnessStatus.READY;
        }
        return new FreshnessCounts(status, unseen, lowExposure, saturated);
    }

    private void collectRecentMistakes(
            UUID userId,
            Map<ConceptKey, Set<UUID>> missedGroupsByConcept,
            Map<ConceptKey, Map<String, Set<UUID>>> misconceptionGroupsByConcept) {
        Instant since = Instant.now().minus(RECURRING_WINDOW_DAYS, ChronoUnit.DAYS);
        List<AssessmentAnswer> recentWrong = answerRepository.findRecentIncorrectAnswersForUser(
                userId, since, PageRequest.of(0, MAX_RECENT_INCORRECT_ROWS));

        Set<UUID> seenAttempts = new LinkedHashMap<UUID, Boolean>().keySet();
        List<UUID> attemptOrder = new ArrayList<>();
        for (AssessmentAnswer ans : recentWrong) {
            UUID aid = ans.getAttempt().getId();
            if (!attemptOrder.contains(aid)) {
                if (attemptOrder.size() >= RECURRING_MAX_ATTEMPTS) {
                    continue;
                }
                attemptOrder.add(aid);
            }
            Question q = ans.getQuestion();
            UUID gid = q.getQuestionGroupId() != null ? q.getQuestionGroupId() : q.getId();
            String selectedId = ans.getSelectedOptionId();
            String misconceptionTag = null;
            if (selectedId != null && q.getOptions() != null) {
                for (QuestionOption opt : q.getOptions()) {
                    if (selectedId.equals(opt.id()) && opt.misconceptionTag() != null && !opt.misconceptionTag().isBlank()) {
                        misconceptionTag = opt.misconceptionTag();
                        break;
                    }
                }
            }

            recordMistakeForKey(new ConceptKey(ConceptGranularity.SKILL, q.getSkill().getId()), gid, misconceptionTag, missedGroupsByConcept, misconceptionGroupsByConcept);
            if (q.getTopic() != null) {
                recordMistakeForKey(new ConceptKey(ConceptGranularity.TOPIC, q.getTopic().getId()), gid, misconceptionTag, missedGroupsByConcept, misconceptionGroupsByConcept);
            }
            if (q.getSubtopic() != null) {
                recordMistakeForKey(new ConceptKey(ConceptGranularity.SUBTOPIC, q.getSubtopic().getId()), gid, misconceptionTag, missedGroupsByConcept, misconceptionGroupsByConcept);
            }
        }
    }

    private void recordMistakeForKey(
            ConceptKey key,
            UUID groupId,
            String misconceptionTag,
            Map<ConceptKey, Set<UUID>> missedGroupsByConcept,
            Map<ConceptKey, Map<String, Set<UUID>>> misconceptionGroupsByConcept) {
        missedGroupsByConcept.computeIfAbsent(key, ignored -> new HashSet<>()).add(groupId);
        if (misconceptionTag != null) {
            misconceptionGroupsByConcept
                    .computeIfAbsent(key, ignored -> new HashMap<>())
                    .computeIfAbsent(misconceptionTag, ignored -> new HashSet<>())
                    .add(groupId);
        }
    }

    private void checkIfUnmet(
            ConceptKey key,
            UUID parentSkillId,
            Map<UUID, RoleSkill> roleSkillsBySkillId,
            Map<ConceptKey, StudentCompetencyProfile> profilesByKey,
            Set<ConceptKey> unmetOrWeakConcepts) {
        StudentCompetencyProfile p = profilesByKey.get(key);
        if (p == null || p.getEvidenceStatus() != EvidenceStatus.MEASURED || p.getProficiencyScore() == null) {
            return;
        }
        RoleSkill rs = roleSkillsBySkillId.get(parentSkillId);
        BigDecimal target = rs != null ? rs.getRequiredLevel() : DEFAULT_TARGET_SCORE;
        if (p.getProficiencyScore().compareTo(target) < 0) {
            unmetOrWeakConcepts.add(key);
        }
    }

    private CareerRole resolveRole(UUID roleId) {
        if (roleId != null) {
            return careerRoleRepository.findById(roleId)
                    .orElseThrow(() -> new ResourceNotFoundException("ROLE_NOT_FOUND", "Career role not found"));
        }
        return careerRoleRepository.findAllByOrderByNameAsc().stream().findFirst().orElse(null);
    }

    private Map<ConceptKey, List<Question>> indexQuestionsByConcept(List<Question> published) {
        Map<ConceptKey, List<Question>> map = new HashMap<>();
        for (Question q : published) {
            map.computeIfAbsent(new ConceptKey(ConceptGranularity.SKILL, q.getSkill().getId()), ignored -> new ArrayList<>()).add(q);
            if (q.getTopic() != null) {
                map.computeIfAbsent(new ConceptKey(ConceptGranularity.TOPIC, q.getTopic().getId()), ignored -> new ArrayList<>()).add(q);
            }
            if (q.getSubtopic() != null) {
                map.computeIfAbsent(new ConceptKey(ConceptGranularity.SUBTOPIC, q.getSubtopic().getId()), ignored -> new ArrayList<>()).add(q);
            }
        }
        return map;
    }

    private static int granularityRank(ConceptGranularity g) {
        return switch (g) {
            case SKILL -> 0;
            case TOPIC -> 1;
            case SUBTOPIC -> 2;
        };
    }

    private static ConceptKey toConceptKey(ConceptType type, Skill s, SkillTopic t, SkillSubtopic st) {
        return switch (type) {
            case SKILL -> s != null ? new ConceptKey(ConceptGranularity.SKILL, s.getId()) : null;
            case TOPIC -> t != null ? new ConceptKey(ConceptGranularity.TOPIC, t.getId()) : null;
            case SUBTOPIC -> st != null ? new ConceptKey(ConceptGranularity.SUBTOPIC, st.getId()) : null;
        };
    }

    private static String conceptName(ConceptType type, Skill s, SkillTopic t, SkillSubtopic st) {
        return switch (type) {
            case SKILL -> s != null ? s.getName() : null;
            case TOPIC -> t != null ? t.getName() : null;
            case SUBTOPIC -> st != null ? st.getName() : null;
        };
    }

    private static String buildExplanation(
            DiagnosticCategory cat,
            String name,
            BigDecimal proficiency,
            BigDecimal target,
            int recurringMissed,
            int blockedDownstream,
            FreshnessCounts freshness) {
        return switch (cat) {
            case UNASSESSED -> name + " has not been assessed yet; take a diagnostic assessment to establish baseline evidence.";
            case INSUFFICIENT_EVIDENCE -> name + " has insufficient evidence for reliable classification; collect additional independent questions.";
            case DEMONSTRATED_WEAKNESS -> name + " is measured at " + proficiency + "% (below " + target + "% target)"
                    + (recurringMissed > 0 ? " with " + recurringMissed + " recurring missed question group(s)" : "")
                    + (blockedDownstream > 0 ? " and blocks " + blockedDownstream + " downstream concept(s)" : "")
                    + (freshness.status() == FreshnessStatus.BLOCKED_NO_FRESH_QUESTIONS
                    ? ". No fresh non-saturated questions remain; review learning resources first." : ".");
            case DECLINING_PERFORMANCE -> name + " shows a declining longitudinal trend; a targeted reassessment is recommended.";
            case INCONSISTENT_PERFORMANCE -> name + " shows inconsistent performance across comparable attempts; targeted practice is recommended.";
            case MEETS_TARGET -> name + " meets the current " + target + "% target.";
            case STRONG_KNOWLEDGE -> name + " demonstrates strong knowledge (" + proficiency + "%).";
        };
    }
}
