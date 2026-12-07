package com.evolvia.backend.competency.service;

import com.evolvia.backend.assessment.config.AssessmentEvidenceProperties;
import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.entity.AssessmentAnswer;
import com.evolvia.backend.assessment.entity.AssessmentAttempt;
import com.evolvia.backend.assessment.entity.Question;
import com.evolvia.backend.assessment.repository.AssessmentAnswerRepository;
import com.evolvia.backend.assessment.repository.QuestionRepository;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.SkillRepository;
import com.evolvia.backend.competency.config.CompetencyProperties;
import com.evolvia.backend.competency.entity.CompetencyExplanationCode;
import com.evolvia.backend.competency.entity.ConceptGranularity;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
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

    private final UserRepository userRepository;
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
     * Idempotently processes a newly submitted assessment attempt and updates
     * longitudinal Skill, Topic, and Subtopic competency profiles for the student.
     */
    @Transactional
    public void processSubmittedAttempt(AssessmentAttempt attempt) {
        UUID userId = attempt.getUser().getId();
        User user = userRepository.findByIdForUpdate(userId).orElseThrow();

        if (processingLogRepository.existsById(attempt.getId())) {
            return;
        }
        processingLogRepository.save(new com.evolvia.backend.competency.entity.CompetencyProcessingLog(
                attempt.getId(),
                competencyProperties.getAlgorithmVersion(),
                Instant.now()));

        List<AssessmentAnswer> allSubmitted = answerRepository.findSubmittedAnswersChronological(userId);
        if (allSubmitted.isEmpty()) {
            return;
        }

        Set<MasteryEstimationEngine.ConceptKey> touchedKeys = new HashSet<>();
        for (AssessmentAnswer ans : allSubmitted) {
            if (ans.getAttempt().getId().equals(attempt.getId())) {
                Question q = ans.getQuestion();
                touchedKeys.add(new MasteryEstimationEngine.ConceptKey(ConceptGranularity.SKILL, q.getSkill().getId()));
                if (q.getTopic() != null) {
                    touchedKeys.add(new MasteryEstimationEngine.ConceptKey(ConceptGranularity.TOPIC, q.getTopic().getId()));
                }
                if (q.getSubtopic() != null) {
                    touchedKeys.add(new MasteryEstimationEngine.ConceptKey(ConceptGranularity.SUBTOPIC, q.getSubtopic().getId()));
                }
            }
        }

        Map<UUID, MasteryEstimationEngine.SkillMetadata> skillMetadata = loadSkillMetadata(allSubmitted);
        List<MasteryEstimationEngine.AnswerObservation> observations = toObservations(allSubmitted);
        Map<MasteryEstimationEngine.ConceptKey, MasteryEstimationEngine.ConceptEstimate> estimates =
                estimationEngine.computeAll(observations, skillMetadata, evidenceProperties);

        Map<MasteryEstimationEngine.ConceptKey, StudentCompetencyProfile> existingByKey = indexExistingProfiles(userId);

        for (MasteryEstimationEngine.ConceptKey key : touchedKeys) {
            MasteryEstimationEngine.ConceptEstimate est = estimates.get(key);
            if (est == null) {
                continue;
            }
            StudentCompetencyProfile existing = existingByKey.get(key);
            BigDecimal priorProficiency = existing != null ? existing.getProficiencyScore() : null;
            EvidenceStatus priorStatus = existing != null ? existing.getEvidenceStatus() : EvidenceStatus.UNKNOWN;

            StudentCompetencyProfile profile = existing != null ? existing : buildEmptyProfile(user, key);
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
                    competencyProperties.getAlgorithmVersion()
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
                    .algorithmVersion(competencyProperties.getAlgorithmVersion())
                    .createdAt(attempt.getSubmittedAt())
                    .build());
        }
    }

    /**
     * Deterministically rebuilds all longitudinal competency profiles and events
     * for a single student from their chronological SUBMITTED attempts.
     */
    @Transactional
    public void rebuildForUser(UUID userId) {
        User user = userRepository.findByIdForUpdate(userId).orElseThrow();
        eventRepository.deleteByUserId(userId);
        profileRepository.deleteByUserId(userId);
        processingLogRepository.deleteByUserId(userId);

        List<AssessmentAnswer> allSubmitted = answerRepository.findSubmittedAnswersChronological(userId);
        if (allSubmitted.isEmpty()) {
            return;
        }

        // Group chronologically by attempt and replay
        Map<UUID, AssessmentAttempt> attemptsInOrder = new LinkedHashMap<>();
        for (AssessmentAnswer ans : allSubmitted) {
            attemptsInOrder.putIfAbsent(ans.getAttempt().getId(), ans.getAttempt());
        }

        Map<UUID, MasteryEstimationEngine.SkillMetadata> skillMetadata = loadSkillMetadata(allSubmitted);
        List<MasteryEstimationEngine.AnswerObservation> prefixObs = new java.util.ArrayList<>();
        Map<MasteryEstimationEngine.ConceptKey, StudentCompetencyProfile> profileCache = new HashMap<>();

        for (AssessmentAttempt attempt : attemptsInOrder.values()) {
            if (!processingLogRepository.existsById(attempt.getId())) {
                processingLogRepository.save(new com.evolvia.backend.competency.entity.CompetencyProcessingLog(
                        attempt.getId(),
                        competencyProperties.getAlgorithmVersion(),
                        Instant.now()));
            }

            Set<MasteryEstimationEngine.ConceptKey> touched = new HashSet<>();
            for (AssessmentAnswer ans : allSubmitted) {
                if (ans.getAttempt().getId().equals(attempt.getId())) {
                    prefixObs.add(toObservation(ans));
                    Question q = ans.getQuestion();
                    touched.add(new MasteryEstimationEngine.ConceptKey(ConceptGranularity.SKILL, q.getSkill().getId()));
                    if (q.getTopic() != null) {
                        touched.add(new MasteryEstimationEngine.ConceptKey(ConceptGranularity.TOPIC, q.getTopic().getId()));
                    }
                    if (q.getSubtopic() != null) {
                        touched.add(new MasteryEstimationEngine.ConceptKey(ConceptGranularity.SUBTOPIC, q.getSubtopic().getId()));
                    }
                }
            }

            Map<MasteryEstimationEngine.ConceptKey, MasteryEstimationEngine.ConceptEstimate> estimates =
                    estimationEngine.computeAll(prefixObs, skillMetadata, evidenceProperties);

            for (MasteryEstimationEngine.ConceptKey key : touched) {
                MasteryEstimationEngine.ConceptEstimate est = estimates.get(key);
                if (est == null) {
                    continue;
                }
                StudentCompetencyProfile existing = profileCache.get(key);
                BigDecimal priorProficiency = existing != null ? existing.getProficiencyScore() : null;
                EvidenceStatus priorStatus = existing != null ? existing.getEvidenceStatus() : EvidenceStatus.UNKNOWN;

                StudentCompetencyProfile profile = existing != null ? existing : buildEmptyProfile(user, key);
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
                        competencyProperties.getAlgorithmVersion()
                );
                StudentCompetencyProfile saved = profileRepository.save(profile);
                profileCache.put(key, saved);

                eventRepository.save(StudentCompetencyEvent.builder()
                        .profile(saved)
                        .attempt(attempt)
                        .priorProficiency(priorProficiency)
                        .newProficiency(est.proficiencyScore())
                        .priorEvidenceStatus(priorStatus)
                        .newEvidenceStatus(est.evidenceStatus())
                        .trend(est.trend())
                        .explanationCode(est.explanationCode().name())
                        .explanationParams(est.explanationParams())
                        .algorithmVersion(competencyProperties.getAlgorithmVersion())
                        .createdAt(attempt.getSubmittedAt())
                        .build());
            }
        }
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

    private Map<UUID, MasteryEstimationEngine.SkillMetadata> loadSkillMetadata(List<AssessmentAnswer> answers) {
        Set<UUID> skillIds = new HashSet<>();
        for (AssessmentAnswer ans : answers) {
            skillIds.add(ans.getQuestion().getSkill().getId());
        }
        Map<UUID, MasteryEstimationEngine.SkillMetadata> map = new HashMap<>();
        for (UUID skillId : skillIds) {
            int activeTopics = (int) skillTopicRepository.countBySkillIdAndActiveTrue(skillId);
            int distinctDiffs = questionRepository.countDistinctPublishedDifficultiesBySkillId(skillId);
            map.put(skillId, new MasteryEstimationEngine.SkillMetadata(activeTopics, Math.max(1, distinctDiffs)));
        }
        return map;
    }

    private List<MasteryEstimationEngine.AnswerObservation> toObservations(List<AssessmentAnswer> answers) {
        return answers.stream().map(this::toObservation).toList();
    }

    private MasteryEstimationEngine.AnswerObservation toObservation(AssessmentAnswer ans) {
        Question q = ans.getQuestion();
        return new MasteryEstimationEngine.AnswerObservation(
                ans.getAttempt().getId(),
                ans.getAttempt().getSubmittedAt(),
                q.getId(),
                q.getQuestionGroupId(),
                q.getDifficulty(),
                q.getSkill().getId(),
                q.getTopic() != null ? q.getTopic().getId() : null,
                q.getSubtopic() != null ? q.getSubtopic().getId() : null,
                Boolean.TRUE.equals(ans.getIsCorrect())
        );
    }

    private Map<MasteryEstimationEngine.ConceptKey, StudentCompetencyProfile> indexExistingProfiles(UUID userId) {
        Map<MasteryEstimationEngine.ConceptKey, StudentCompetencyProfile> map = new HashMap<>();
        for (StudentCompetencyProfile p : profileRepository.findByUserId(userId)) {
            map.put(new MasteryEstimationEngine.ConceptKey(p.getGranularity(), p.conceptId()), p);
        }
        return map;
    }

    private StudentCompetencyProfile buildEmptyProfile(User user, MasteryEstimationEngine.ConceptKey key) {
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
                .proficiencyBand(com.evolvia.backend.competency.entity.ProficiencyBand.UNVERIFIED)
                .trend(com.evolvia.backend.competency.entity.CompetencyTrend.INSUFFICIENT_HISTORY)
                .effectiveQuestionCount(BigDecimal.ZERO)
                .algorithmVersion(competencyProperties.getAlgorithmVersion())
                .build();
    }
}
