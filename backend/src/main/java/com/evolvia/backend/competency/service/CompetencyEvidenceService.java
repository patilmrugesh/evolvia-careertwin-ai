package com.evolvia.backend.competency.service;

import com.evolvia.backend.assessment.config.AssessmentEvidenceProperties;
import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.entity.AssessmentAttempt;
import com.evolvia.backend.assessment.entity.AttemptStatus;
import com.evolvia.backend.assessment.repository.AssessmentAnswerRepository;
import com.evolvia.backend.assessment.repository.AssessmentAttemptRepository;
import com.evolvia.backend.assessment.repository.QuestionRepository;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.SkillRepository;
import com.evolvia.backend.competency.config.CompetencyProperties;
import com.evolvia.backend.competency.entity.CompetencyExplanationCode;
import com.evolvia.backend.competency.entity.CompetencyProcessingLog;
import com.evolvia.backend.competency.entity.CompetencyProcessingLogId;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.entity.ProficiencyBand;
import com.evolvia.backend.competency.entity.StudentCompetencyEvent;
import com.evolvia.backend.competency.entity.StudentCompetencyProfile;
import com.evolvia.backend.competency.repository.CompetencyProcessingLogRepository;
import com.evolvia.backend.competency.repository.StudentCompetencyEventRepository;
import com.evolvia.backend.competency.repository.StudentCompetencyProfileRepository;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.taxonomy.repository.SkillSubtopicRepository;
import com.evolvia.backend.taxonomy.repository.SkillTopicRepository;
import com.evolvia.backend.user.entity.User;
import com.evolvia.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CompetencyEvidenceService {

    private static final int ANSWER_PAGE_SIZE = 500;

    private final UserRepository userRepository;
    private final AssessmentAttemptRepository attemptRepository;
    private final AssessmentAnswerRepository answerRepository;
    private final QuestionRepository questionRepository;
    private final SkillRepository skillRepository;
    private final SkillTopicRepository skillTopicRepository;
    private final SkillSubtopicRepository skillSubtopicRepository;
    private final StudentCompetencyProfileRepository profileRepository;
    private final StudentCompetencyEventRepository eventRepository;
    private final CompetencyProcessingLogRepository processingLogRepository;
    private final MasteryEstimationEngine estimationEngine;
    private final AssessmentEvidenceProperties evidenceProperties;
    private final CompetencyProperties competencyProperties;

    /**
     * Idempotently processes a newly submitted assessment attempt under the active
     * algorithm version, using pessimistic user-row locking to prevent lost updates.
     */
    @Transactional
    public void processSubmittedAttempt(AssessmentAttempt attempt) {
        UUID userId = attempt.getUser().getId();
        User user = userRepository.findByIdForUpdate(userId).orElseThrow();
        String version = competencyProperties.getAlgorithmVersion();

        CompetencyProcessingLogId logId = new CompetencyProcessingLogId(attempt.getId(), version);
        if (processingLogRepository.existsById(logId)) {
            return;
        }
        processingLogRepository.save(new CompetencyProcessingLog(logId, Instant.now()));

        List<MasteryEstimationEngine.AnswerObservation> allAssigned = loadAssignedObservationsBounded(userId);
        if (allAssigned.isEmpty()) {
            return;
        }

        Set<MasteryEstimationEngine.ConceptKey> touchedKeys = new HashSet<>();
        for (MasteryEstimationEngine.AnswerObservation obs : allAssigned) {
            if (obs.attemptId().equals(attempt.getId())) {
                touchedKeys.add(new MasteryEstimationEngine.ConceptKey(ConceptGranularity.SKILL, obs.skillId()));
                if (obs.topicId() != null) {
                    touchedKeys.add(new MasteryEstimationEngine.ConceptKey(ConceptGranularity.TOPIC, obs.topicId()));
                }
                if (obs.subtopicId() != null) {
                    touchedKeys.add(new MasteryEstimationEngine.ConceptKey(ConceptGranularity.SUBTOPIC, obs.subtopicId()));
                }
            }
        }

        Map<UUID, MasteryEstimationEngine.SkillMetadata> skillMetadata = loadSkillMetadata(allAssigned);
        Map<MasteryEstimationEngine.ConceptKey, MasteryEstimationEngine.ConceptEstimate> estimates =
                estimationEngine.computeAll(allAssigned, skillMetadata, evidenceProperties);

        profileRepository.deactivateOtherVersionsForUser(userId, version);
        Map<MasteryEstimationEngine.ConceptKey, StudentCompetencyProfile> existingByKey =
                indexExistingProfiles(userId, version);

        for (MasteryEstimationEngine.ConceptKey key : touchedKeys) {
            MasteryEstimationEngine.ConceptEstimate est = estimates.get(key);
            if (est == null) {
                continue;
            }
            StudentCompetencyProfile existing = existingByKey.get(key);
            BigDecimal priorProficiency = existing != null ? existing.getProficiencyScore() : null;
            EvidenceStatus priorStatus = existing != null ? existing.getEvidenceStatus() : EvidenceStatus.UNKNOWN;

            StudentCompetencyProfile profile = existing != null ? existing : buildEmptyProfile(user, key, version, true);
            profile.applyEstimate(
                    est.proficiencyScore(),
                    est.evidenceStatus(),
                    est.proficiencyBand(),
                    est.trend(),
                    est.consistencyScore(),
                    est.distinctQuestionGroups(),
                    est.effectiveQuestionCount(),
                    est.correctCount(),
                    est.totalAnswers(),
                    est.contributingAttempts(),
                    est.easyCount(),
                    est.mediumCount(),
                    est.hardCount(),
                    est.coveredTopics(),
                    est.totalTopics(),
                    est.firstAssessedAt(),
                    est.lastAssessedAt(),
                    version
            );
            StudentCompetencyProfile savedProfile = profileRepository.save(profile);

            eventRepository.save(StudentCompetencyEvent.builder()
                    .profile(savedProfile)
                    .attempt(attempt)
                    .priorProficiency(priorProficiency)
                    .newProficiency(est.proficiencyScore())
                    .priorEvidenceStatus(priorStatus)
                    .newEvidenceStatus(est.evidenceStatus())
                    .trend(est.trend())
                    .explanationCode(est.explanationCode().name())
                    .explanationParams(est.explanationParams())
                    .algorithmVersion(version)
                    .createdAt(attempt.getSubmittedAt())
                    .build());
        }
    }

    /**
     * Deterministically rebuilds all longitudinal competency profiles and events
     * for a single student under the active algorithm version.
     */
    @Transactional
    public void rebuildForUser(UUID userId) {
        User user = userRepository.findByIdForUpdate(userId).orElseThrow();
        String version = competencyProperties.getAlgorithmVersion();

        eventRepository.deleteByUserIdAndAlgorithmVersion(userId, version);
        profileRepository.deleteByUserIdAndAlgorithmVersion(userId, version);
        processingLogRepository.deleteByUserIdAndAlgorithmVersion(userId, version);

        List<MasteryEstimationEngine.AnswerObservation> allObs = loadAssignedObservationsBounded(userId);
        if (allObs.isEmpty()) {
            return;
        }

        record SubmittedAttemptMeta(UUID attemptId, Instant submittedAt) {}
        Map<UUID, SubmittedAttemptMeta> submittedMetaById = new LinkedHashMap<>();
        allObs.stream()
                .filter(o -> o.attemptStatus() == AttemptStatus.SUBMITTED && o.submittedAt() != null)
                .sorted(java.util.Comparator.comparing(MasteryEstimationEngine.AnswerObservation::submittedAt)
                        .thenComparing(MasteryEstimationEngine.AnswerObservation::attemptId))
                .forEach(o -> submittedMetaById.putIfAbsent(
                        o.attemptId(), new SubmittedAttemptMeta(o.attemptId(), o.submittedAt())));

        Map<UUID, List<MasteryEstimationEngine.AnswerObservation>> obsByAttempt = new HashMap<>();
        List<MasteryEstimationEngine.AnswerObservation> prefixObs = new ArrayList<>();
        for (MasteryEstimationEngine.AnswerObservation obs : allObs) {
            if (obs.attemptStatus() == AttemptStatus.STARTED) {
                prefixObs.add(obs);
            } else if (obs.attemptStatus() == AttemptStatus.SUBMITTED) {
                obsByAttempt.computeIfAbsent(obs.attemptId(), ignored -> new ArrayList<>()).add(obs);
            }
        }

        Map<UUID, MasteryEstimationEngine.SkillMetadata> skillMetadata = loadSkillMetadata(allObs);
        Map<MasteryEstimationEngine.ConceptKey, StudentCompetencyProfile> profileCache = new HashMap<>();

        for (SubmittedAttemptMeta attemptMeta : submittedMetaById.values()) {
            CompetencyProcessingLogId logId = new CompetencyProcessingLogId(attemptMeta.attemptId(), version);
            if (!processingLogRepository.existsById(logId)) {
                processingLogRepository.save(new CompetencyProcessingLog(logId, Instant.now()));
            }

            List<MasteryEstimationEngine.AnswerObservation> attemptObs =
                    obsByAttempt.getOrDefault(attemptMeta.attemptId(), List.of());
            prefixObs.addAll(attemptObs);

            Set<MasteryEstimationEngine.ConceptKey> touched = new HashSet<>();
            for (MasteryEstimationEngine.AnswerObservation obs : attemptObs) {
                touched.add(new MasteryEstimationEngine.ConceptKey(ConceptGranularity.SKILL, obs.skillId()));
                if (obs.topicId() != null) {
                    touched.add(new MasteryEstimationEngine.ConceptKey(ConceptGranularity.TOPIC, obs.topicId()));
                }
                if (obs.subtopicId() != null) {
                    touched.add(new MasteryEstimationEngine.ConceptKey(ConceptGranularity.SUBTOPIC, obs.subtopicId()));
                }
            }

            Map<MasteryEstimationEngine.ConceptKey, MasteryEstimationEngine.ConceptEstimate> estimates =
                    estimationEngine.computeAll(prefixObs, skillMetadata, evidenceProperties);

            AssessmentAttempt attemptRef = attemptRepository.getReferenceById(attemptMeta.attemptId());
            for (MasteryEstimationEngine.ConceptKey key : touched) {
                MasteryEstimationEngine.ConceptEstimate est = estimates.get(key);
                if (est == null) {
                    continue;
                }
                StudentCompetencyProfile existing = profileCache.get(key);
                BigDecimal priorProficiency = existing != null ? existing.getProficiencyScore() : null;
                EvidenceStatus priorStatus = existing != null ? existing.getEvidenceStatus() : EvidenceStatus.UNKNOWN;

                StudentCompetencyProfile profile = existing != null ? existing : buildEmptyProfile(user, key, version, false);
                profile.applyEstimate(
                        est.proficiencyScore(),
                        est.evidenceStatus(),
                        est.proficiencyBand(),
                        est.trend(),
                        est.consistencyScore(),
                        est.distinctQuestionGroups(),
                        est.effectiveQuestionCount(),
                        est.correctCount(),
                        est.totalAnswers(),
                        est.contributingAttempts(),
                        est.easyCount(),
                        est.mediumCount(),
                        est.hardCount(),
                        est.coveredTopics(),
                        est.totalTopics(),
                        est.firstAssessedAt(),
                        est.lastAssessedAt(),
                        version
                );
                StudentCompetencyProfile saved = profileRepository.save(profile);
                profileCache.put(key, saved);

                eventRepository.save(StudentCompetencyEvent.builder()
                        .profile(saved)
                        .attempt(attemptRef)
                        .priorProficiency(priorProficiency)
                        .newProficiency(est.proficiencyScore())
                        .priorEvidenceStatus(priorStatus)
                        .newEvidenceStatus(est.evidenceStatus())
                        .trend(est.trend())
                        .explanationCode(est.explanationCode().name())
                        .explanationParams(est.explanationParams())
                        .algorithmVersion(version)
                        .createdAt(attemptMeta.submittedAt())
                        .build());
            }
        }

        // Atomically switch active profiles to the completely rebuilt version
        profileRepository.deactivateOtherVersionsForUser(userId, version);
        profileRepository.activateVersionForUser(userId, version);
    }

    public static String renderExplanation(String codeName, String conceptName, Map<String, Object> params) {
        CompetencyExplanationCode code;
        try {
            code = CompetencyExplanationCode.valueOf(codeName);
        } catch (IllegalArgumentException ex) {
            return conceptName + " competency estimate updated.";
        }
        int groups = ((Number) params.getOrDefault("distinctQuestionGroups", 0)).intValue();
        int coveredTopics = ((Number) params.getOrDefault("coveredTopics", 0)).intValue();
        int totalTopics = ((Number) params.getOrDefault("totalTopics", 0)).intValue();
        return switch (code) {
            case EVIDENCE_PROMOTED_TO_MEASURED ->
                    conceptName + " reached MEASURED status across " + groups + " distinct question groups.";
            case COMPETENCY_IMPROVED_UNSEEN ->
                    conceptName + " proficiency improved across recent comparable assessments (" + groups + " distinct question groups).";
            case COMPETENCY_DECLINED ->
                    conceptName + " proficiency declined on recent comparable assessments; targeted practice is recommended.";
            case COMPETENCY_STABLE ->
                    conceptName + " proficiency remained stable across " + groups + " distinct question groups.";
            case EVIDENCE_SATURATED_REPEATED_QUESTIONS ->
                    conceptName + " evidence remains INSUFFICIENT_EVIDENCE because repeated question groups were saturated.";
            case INSUFFICIENT_TOPIC_BREADTH ->
                    conceptName + " remains INSUFFICIENT_EVIDENCE (" + coveredTopics + "/" + totalTopics + " topics covered; broader topic coverage is required).";
            case MEASURED_ZERO_PROFICIENCY ->
                    conceptName + " is MEASURED at 0.00% across " + groups + " distinct question groups.";
            case INITIAL_EVIDENCE_RECORDED ->
                    conceptName + " recorded initial assessment evidence (" + groups + " distinct question groups; additional distinct evidence needed for MEASURED).";
        };
    }

    private List<MasteryEstimationEngine.AnswerObservation> loadAssignedObservationsBounded(UUID userId) {
        List<MasteryEstimationEngine.AnswerObservation> all = new ArrayList<>();
        int page = 0;
        while (true) {
            List<AssessmentAnswerRepository.AssignedObservationRow> chunk =
                    answerRepository.findAssignedObservationRowsChronological(userId, PageRequest.of(page, ANSWER_PAGE_SIZE));
            if (chunk.isEmpty()) {
                break;
            }
            for (AssessmentAnswerRepository.AssignedObservationRow row : chunk) {
                all.add(new MasteryEstimationEngine.AnswerObservation(
                        row.attemptId(),
                        row.attemptStatus(),
                        row.startedAt(),
                        row.submittedAt(),
                        row.questionId(),
                        row.questionGroupId(),
                        row.difficulty(),
                        row.skillId(),
                        row.topicId(),
                        row.subtopicId(),
                        Boolean.TRUE.equals(row.isCorrect())
                ));
            }
            if (chunk.size() < ANSWER_PAGE_SIZE) {
                break;
            }
            page++;
        }
        return all;
    }

    private Map<UUID, MasteryEstimationEngine.SkillMetadata> loadSkillMetadata(
            List<MasteryEstimationEngine.AnswerObservation> observations) {
        Set<UUID> skillIds = new HashSet<>();
        for (MasteryEstimationEngine.AnswerObservation obs : observations) {
            skillIds.add(obs.skillId());
        }
        Map<UUID, MasteryEstimationEngine.SkillMetadata> map = new HashMap<>();
        for (UUID skillId : skillIds) {
            int activeTopics = (int) skillTopicRepository.countBySkillIdAndActiveTrue(skillId);
            int distinctDiffs = questionRepository.countDistinctPublishedDifficultiesBySkillId(skillId);
            map.put(skillId, new MasteryEstimationEngine.SkillMetadata(activeTopics, Math.max(1, distinctDiffs)));
        }
        return map;
    }

    private Map<MasteryEstimationEngine.ConceptKey, StudentCompetencyProfile> indexExistingProfiles(
            UUID userId, String version) {
        Map<MasteryEstimationEngine.ConceptKey, StudentCompetencyProfile> map = new HashMap<>();
        for (StudentCompetencyProfile p : profileRepository.findByUserIdAndAlgorithmVersionAndIsActiveTrue(userId, version)) {
            map.put(new MasteryEstimationEngine.ConceptKey(p.getGranularity(), p.conceptId()), p);
        }
        return map;
    }

    private StudentCompetencyProfile buildEmptyProfile(
            User user, MasteryEstimationEngine.ConceptKey key, String version, boolean isActive) {
        Skill skill = key.granularity() == ConceptGranularity.SKILL
                ? skillRepository.getReferenceById(key.conceptId()) : null;
        SkillTopic topic = key.granularity() == ConceptGranularity.TOPIC
                ? skillTopicRepository.getReferenceById(key.conceptId()) : null;
        SkillSubtopic subtopic = key.granularity() == ConceptGranularity.SUBTOPIC
                ? skillSubtopicRepository.getReferenceById(key.conceptId()) : null;

        return StudentCompetencyProfile.builder()
                .user(user)
                .granularity(key.granularity())
                .skill(skill)
                .topic(topic)
                .subtopic(subtopic)
                .evidenceStatus(EvidenceStatus.UNKNOWN)
                .proficiencyBand(ProficiencyBand.UNVERIFIED)
                .trend(com.evolvia.backend.competency.entity.CompetencyTrend.INSUFFICIENT_HISTORY)
                .effectiveQuestionCount(BigDecimal.ZERO)
                .algorithmVersion(version)
                .isActive(isActive)
                .build();
    }
}
