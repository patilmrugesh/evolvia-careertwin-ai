package com.evolvia.backend.assessment.service;

import com.evolvia.backend.adaptive.entity.AdaptiveStrategyHistory;
import com.evolvia.backend.adaptive.repository.AdaptiveStrategyHistoryRepository;
import com.evolvia.backend.adaptive.service.AdaptiveLearningService;
import com.evolvia.backend.assessment.config.AssessmentEvidenceProperties;
import com.evolvia.backend.assessment.dto.AssessmentAttemptResponse;
import com.evolvia.backend.assessment.dto.AssessmentCoverageResponse;
import com.evolvia.backend.assessment.dto.AssessmentHistoryItemResponse;
import com.evolvia.backend.assessment.dto.AssessmentQuestionDto;
import com.evolvia.backend.assessment.dto.AssessmentResultResponse;
import com.evolvia.backend.assessment.dto.QuestionReviewDto;
import com.evolvia.backend.assessment.dto.SkillScoreDto;
import com.evolvia.backend.assessment.dto.StartAssessmentRequest;
import com.evolvia.backend.assessment.dto.SubmitAnswerItemDto;
import com.evolvia.backend.assessment.dto.SubmitAssessmentRequest;
import com.evolvia.backend.assessment.dto.SubtopicScoreDto;
import com.evolvia.backend.assessment.dto.TargetedOutcomeDto;
import com.evolvia.backend.assessment.dto.TopicScoreDto;
import com.evolvia.backend.assessment.entity.AssessmentAnswer;
import com.evolvia.backend.assessment.entity.AssessmentAnswerId;
import com.evolvia.backend.assessment.entity.AssessmentAttempt;
import com.evolvia.backend.assessment.entity.AssessmentScopeType;
import com.evolvia.backend.assessment.entity.AttemptStatus;
import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.assessment.entity.Question;
import com.evolvia.backend.assessment.entity.QuestionOption;
import com.evolvia.backend.assessment.entity.QuestionReviewStatus;
import com.evolvia.backend.competency.config.CompetencyProperties;
import com.evolvia.backend.competency.entity.StudentCompetencyProfile;
import com.evolvia.backend.competency.repository.StudentCompetencyProfileRepository;
import com.evolvia.backend.diagnostic.entity.ReassessmentPlan;
import com.evolvia.backend.diagnostic.entity.ReassessmentPlanTarget;
import com.evolvia.backend.diagnostic.repository.ReassessmentPlanRepository;
import com.evolvia.backend.diagnostic.repository.ReassessmentPlanTargetRepository;
import com.evolvia.backend.assessment.entity.StudentSkillScore;
import com.evolvia.backend.assessment.entity.StudentSubtopicScore;
import com.evolvia.backend.assessment.entity.StudentTopicScore;
import com.evolvia.backend.assessment.repository.AssessmentAnswerRepository;
import com.evolvia.backend.assessment.repository.AssessmentAttemptRepository;
import com.evolvia.backend.assessment.repository.QuestionRepository;
import com.evolvia.backend.assessment.repository.StudentSkillScoreRepository;
import com.evolvia.backend.assessment.repository.StudentSubtopicScoreRepository;
import com.evolvia.backend.assessment.repository.StudentTopicScoreRepository;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.competency.service.CompetencyEvidenceService;
import com.evolvia.backend.career.entity.RoleSkill;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.RoleSkillRepository;
import com.evolvia.backend.career.repository.SkillRepository;
import com.evolvia.backend.common.exception.ConflictException;
import com.evolvia.backend.common.exception.ResourceNotFoundException;
import com.evolvia.backend.profile.repository.StudentProfileRepository;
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
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Deterministic server-side assessment engine supporting career-role, skill,
 * topic, subtopic, and comprehensive scopes with immutable question versioning
 * and granular evidence sufficiency.
 */
@Service
@RequiredArgsConstructor
public class AssessmentService {

    private final AssessmentAttemptRepository attemptRepository;
    private final AssessmentAnswerRepository answerRepository;
    private final StudentSkillScoreRepository skillScoreRepository;
    private final StudentTopicScoreRepository topicScoreRepository;
    private final StudentSubtopicScoreRepository subtopicScoreRepository;
    private final QuestionRepository questionRepository;
    private final CareerRoleRepository careerRoleRepository;
    private final RoleSkillRepository roleSkillRepository;
    private final SkillRepository skillRepository;
    private final SkillTopicRepository skillTopicRepository;
    private final SkillSubtopicRepository skillSubtopicRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;
    private final QuestionSelectionEngine questionSelectionEngine;
    private final GranularScoringService granularScoringService;
    private final AssessmentEvidenceProperties evidenceProperties;
    private final CompetencyEvidenceService competencyEvidenceService;
    private final CompetencyProperties competencyProperties;
    private final StudentCompetencyProfileRepository competencyProfileRepository;
    private final ReassessmentPlanRepository reassessmentPlanRepository;
    private final ReassessmentPlanTargetRepository reassessmentPlanTargetRepository;
    private final org.springframework.beans.factory.ObjectProvider<AdaptiveLearningService> adaptiveLearningServiceProvider;
    private final org.springframework.beans.factory.ObjectProvider<AdaptiveStrategyHistoryRepository> strategyHistoryRepositoryProvider;

    private record ResolvedScope(
            AssessmentScopeType scopeType,
            CareerRole role,
            Skill skill,
            SkillTopic topic,
            SkillSubtopic subtopic,
            String label
    ) {
        UUID scopeId() {
            return switch (scopeType) {
                case COMPREHENSIVE -> null;
                case ROLE -> role.getId();
                case SKILL -> skill.getId();
                case TOPIC -> topic.getId();
                case SUBTOPIC -> subtopic.getId();
                case TARGETED_REASSESSMENT -> null;
            };
        }
    }

    @Transactional(readOnly = true)
    public AssessmentCoverageResponse getCoverage(AssessmentScopeType scopeType, UUID scopeId) {
        AssessmentScopeType effectiveType = scopeType != null ? scopeType : AssessmentScopeType.COMPREHENSIVE;
        ResolvedScope resolved = resolveScope(new StartAssessmentRequest(null, effectiveType, scopeId, null));
        List<Question> candidates = loadPublishedCandidates(resolved);

        int easy = 0;
        int medium = 0;
        int hard = 0;
        Set<UUID> coveredTopicIds = new HashSet<>();
        for (Question q : candidates) {
            switch (q.getDifficulty()) {
                case EASY -> easy++;
                case MEDIUM -> medium++;
                case HARD -> hard++;
            }
            if (q.getTopic() != null) {
                coveredTopicIds.add(q.getTopic().getId());
            }
        }

        int totalTopics = switch (effectiveType) {
            case COMPREHENSIVE -> (int) skillTopicRepository.countByActiveTrue();
            case ROLE -> {
                List<UUID> skillIds = roleSkillRepository.findByIdRoleIdOrderByWeightDescSkillIdAsc(resolved.role().getId())
                        .stream().map(rs -> rs.getSkill().getId()).toList();
                yield skillIds.isEmpty() ? 0
                        : skillTopicRepository.findBySkillIdInAndActiveTrueOrderBySkillIdAscDisplayOrderAsc(skillIds).size();
            }
            case SKILL -> skillTopicRepository.findBySkillIdAndActiveTrueOrderByDisplayOrderAsc(resolved.skill().getId()).size();
            case TOPIC, SUBTOPIC, TARGETED_REASSESSMENT -> 1;
        };

        int minRecommended = switch (effectiveType) {
            case COMPREHENSIVE, ROLE, SKILL, TARGETED_REASSESSMENT -> evidenceProperties.getSkillMinQuestions();
            case TOPIC -> evidenceProperties.getTopicMinQuestions();
            case SUBTOPIC -> evidenceProperties.getSubtopicMinQuestions();
        };

        return new AssessmentCoverageResponse(
                effectiveType,
                resolved.scopeId(),
                resolved.label(),
                candidates.size(),
                easy,
                medium,
                hard,
                coveredTopicIds.size(),
                totalTopics,
                minRecommended,
                !candidates.isEmpty()
        );
    }

    @Transactional
    public AssessmentAttemptResponse startTargetedAttempt(
            User user,
            ReassessmentPlan plan,
            List<Question> questions,
            int availableCount,
            String coverageNotice) {
        AssessmentAttempt attempt = attemptRepository.save(
                AssessmentAttempt.builder()
                        .user(user)
                        .scopeType(AssessmentScopeType.TARGETED_REASSESSMENT)
                        .reassessmentPlan(plan)
                        .requestedQuestionCount(plan.getRequestedQuestionCount())
                        .status(AttemptStatus.STARTED)
                        .build()
        );

        List<AssessmentAnswer> initialAnswers = questions.stream()
                .map(q -> AssessmentAnswer.builder()
                        .id(new AssessmentAnswerId(attempt.getId(), q.getId()))
                        .attempt(attempt)
                        .question(q)
                        .questionVersion(q.getVersion())
                        .build())
                .toList();
        answerRepository.saveAll(initialAnswers);

        return toAttemptResponse(attempt, questions, availableCount, coverageNotice);
    }

    @Transactional
    public AssessmentAttemptResponse startAssessment(UUID userId, StartAssessmentRequest request) {
        if (!studentProfileRepository.existsById(userId)) {
            throw new ConflictException("PROFILE_REQUIRED", "Complete your student profile before starting an assessment");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "Authenticated user not found"));

        ResolvedScope scope = resolveScope(request);
        List<Question> candidates = loadPublishedCandidates(scope);
        if (candidates.isEmpty()) {
            throw new ConflictException("NO_QUESTIONS_AVAILABLE", "No published questions are available for this assessment scope");
        }

        Map<UUID, Instant> exposureByGroup = new HashMap<>();
        for (QuestionRepository.QuestionGroupExposure exp : questionRepository.findQuestionGroupExposureByUserId(userId)) {
            exposureByGroup.put(exp.getQuestionGroupId(), exp.getLastExposedAt());
        }

        Integer requestedCount = request != null ? request.questionCount() : null;
        QuestionSelectionEngine.SelectionResult selection = questionSelectionEngine.select(
                candidates,
                exposureByGroup,
                requestedCount
        );
        List<Question> questions = selection.selectedQuestions();
        if (questions.isEmpty()) {
            throw new ConflictException("NO_QUESTIONS_AVAILABLE", "No published questions are available for this assessment scope");
        }

        AssessmentAttempt attempt = attemptRepository.save(
                AssessmentAttempt.builder()
                        .user(user)
                        .role(scope.role())
                        .scopeType(scope.scopeType())
                        .targetSkill(scope.skill())
                        .targetTopic(scope.topic())
                        .targetSubtopic(scope.subtopic())
                        .requestedQuestionCount(requestedCount)
                        .status(AttemptStatus.STARTED)
                        .build()
        );

        List<AssessmentAnswer> initialAnswers = questions.stream()
                .map(q -> AssessmentAnswer.builder()
                        .id(new AssessmentAnswerId(attempt.getId(), q.getId()))
                        .attempt(attempt)
                        .question(q)
                        .questionVersion(q.getVersion())
                        .build())
                .toList();
        answerRepository.saveAll(initialAnswers);

        return toAttemptResponse(attempt, questions, selection.availableCount(), selection.coverageNotice());
    }

    @Transactional(readOnly = true)
    public AssessmentAttemptResponse getAttempt(UUID userId, UUID attemptId) {
        AssessmentAttempt attempt = attemptRepository.findByIdAndUserId(attemptId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("ATTEMPT_NOT_FOUND", "Assessment attempt not found"));

        List<Question> questions = answerRepository
                .findByIdAttemptIdOrderByQuestionSkillIdAscQuestionIdAsc(attemptId)
                .stream()
                .map(AssessmentAnswer::getQuestion)
                .toList();

        return toAttemptResponse(attempt, questions, questions.size(), null);
    }

    @Transactional
    public AssessmentResultResponse submitAssessment(UUID userId, SubmitAssessmentRequest request) {
        AssessmentAttempt attempt = attemptRepository
                .findByIdAndUserIdForUpdate(request.attemptId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("ATTEMPT_NOT_FOUND", "Assessment attempt not found"));

        if (attempt.getStatus() == AttemptStatus.SUBMITTED) {
            throw new ConflictException("ATTEMPT_ALREADY_SUBMITTED", "This assessment attempt has already been submitted");
        }

        List<AssessmentAnswer> assignedAnswers = answerRepository
                .findByIdAttemptIdOrderByQuestionSkillIdAscQuestionIdAsc(attempt.getId());

        Map<UUID, String> submittedByQuestion = validateAndIndexSubmissions(request.answers(), assignedAnswers);

        for (AssessmentAnswer answer : assignedAnswers) {
            Question q = answer.getQuestion();
            String selected = submittedByQuestion.get(q.getId());
            boolean correct = selected != null && q.getCorrectOptionId().equals(selected);
            answer.recordEvaluation(selected, correct);
        }
        answerRepository.saveAll(assignedAnswers);

        Map<UUID, GranularScoringService.SkillCoverageContext> skillContext = buildSkillCoverageContext(assignedAnswers);
        GranularScoringService.ComputedScores computed = granularScoringService.compute(attempt, assignedAnswers, skillContext);

        List<StudentSkillScore> savedSkills = skillScoreRepository.saveAll(computed.skillScores());
        List<StudentTopicScore> savedTopics = topicScoreRepository.saveAll(computed.topicScores());
        List<StudentSubtopicScore> savedSubtopics = subtopicScoreRepository.saveAll(computed.subtopicScores());

        attempt.markSubmitted(Instant.now());
        attemptRepository.save(attempt);

        competencyEvidenceService.processSubmittedAttempt(attempt);

        if (attempt.getScopeType() == AssessmentScopeType.TARGETED_REASSESSMENT
                && attempt.getReassessmentPlan() != null) {
            recordTargetedPlanOutcome(userId, attempt.getReassessmentPlan().getId(), attempt.getSubmittedAt());
        }

        return buildResultResponse(attempt, assignedAnswers, savedSkills, savedTopics, savedSubtopics);
    }

    @Transactional(readOnly = true)
    public AssessmentResultResponse getResults(UUID userId, UUID attemptId) {
        AssessmentAttempt attempt = attemptRepository.findByIdAndUserId(attemptId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("ATTEMPT_NOT_FOUND", "Assessment attempt not found"));

        if (attempt.getStatus() != AttemptStatus.SUBMITTED) {
            throw new ConflictException("ATTEMPT_NOT_SUBMITTED", "Assessment has not been submitted yet");
        }

        List<AssessmentAnswer> answers = answerRepository
                .findByIdAttemptIdOrderByQuestionSkillIdAscQuestionIdAsc(attemptId);
        List<StudentSkillScore> skillScores = skillScoreRepository.findByIdAttemptIdOrderBySkillNameAsc(attemptId);
        List<StudentTopicScore> topicScores = topicScoreRepository.findByIdAttemptIdOrderByTopicDisplayOrderAsc(attemptId);
        List<StudentSubtopicScore> subtopicScores = subtopicScoreRepository.findByIdAttemptIdOrderBySubtopicDisplayOrderAsc(attemptId);

        return buildResultResponse(attempt, answers, skillScores, topicScores, subtopicScores);
    }

    @Transactional(readOnly = true)
    public List<AssessmentHistoryItemResponse> getHistory(UUID userId) {
        List<AssessmentAttempt> attempts = attemptRepository.findByUserIdOrderByStartedAtDesc(userId);
        if (attempts.isEmpty()) {
            return List.of();
        }

        List<UUID> attemptIds = attempts.stream().map(AssessmentAttempt::getId).toList();
        Map<UUID, List<AssessmentAnswer>> answersByAttempt = answerRepository
                .findByIdAttemptIdIn(attemptIds)
                .stream()
                .collect(Collectors.groupingBy(a -> a.getId().getAttemptId()));

        Map<UUID, List<StudentSkillScore>> scoresByAttempt = skillScoreRepository
                .findByIdAttemptIdInOrderBySkillNameAsc(attemptIds)
                .stream()
                .collect(Collectors.groupingBy(s -> s.getId().getAttemptId()));

        return attempts.stream().map(attempt -> {
            List<AssessmentAnswer> answers = answersByAttempt.getOrDefault(attempt.getId(), List.of());
            int total = answers.size();
            int correct = (int) answers.stream().filter(a -> Boolean.TRUE.equals(a.getIsCorrect())).count();
            BigDecimal overall = attempt.getStatus() == AttemptStatus.SUBMITTED
                    ? percentage(correct, total)
                    : null;

            List<SkillScoreDto> skillScores = scoresByAttempt.getOrDefault(attempt.getId(), List.of())
                    .stream()
                    .map(s -> new SkillScoreDto(
                            s.getSkill().getId(),
                            s.getSkill().getName(),
                            s.getScore(),
                            s.getQuestionCount(),
                            s.getEvidenceStatus()
                    ))
                    .toList();

            String scopeLabel = resolveAttemptLabel(attempt);
            return new AssessmentHistoryItemResponse(
                    attempt.getId(),
                    attempt.getRole() != null ? attempt.getRole().getId() : null,
                    attempt.getRole() != null ? attempt.getRole().getName() : scopeLabel,
                    attempt.getScopeType(),
                    attempt.resolveScopeId(),
                    scopeLabel,
                    attempt.getStatus(),
                    attempt.getStartedAt(),
                    attempt.getSubmittedAt(),
                    total,
                    correct,
                    overall,
                    skillScores
            );
        }).toList();
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private ResolvedScope resolveScope(StartAssessmentRequest request) {
        if (request == null) {
            return new ResolvedScope(AssessmentScopeType.COMPREHENSIVE, null, null, null, null, "Comprehensive Assessment");
        }

        UUID legacyRoleId = request.roleId();
        AssessmentScopeType requestedType = request.scopeType();
        UUID requestedScopeId = request.scopeId();

        if (legacyRoleId != null && requestedType != null && requestedType != AssessmentScopeType.ROLE) {
            throw new IllegalArgumentException("Conflicting scope parameters: roleId cannot be combined with scopeType=" + requestedType);
        }
        if (legacyRoleId != null && requestedScopeId != null && !legacyRoleId.equals(requestedScopeId)) {
            throw new IllegalArgumentException("Conflicting scope parameters: roleId and scopeId must match when both are supplied");
        }

        AssessmentScopeType effectiveType;
        UUID effectiveId;
        if (requestedType != null) {
            effectiveType = requestedType;
            effectiveId = requestedScopeId != null ? requestedScopeId : legacyRoleId;
        } else if (legacyRoleId != null) {
            effectiveType = AssessmentScopeType.ROLE;
            effectiveId = legacyRoleId;
        } else {
            effectiveType = AssessmentScopeType.COMPREHENSIVE;
            effectiveId = null;
        }

        if (effectiveType == AssessmentScopeType.COMPREHENSIVE) {
            if (effectiveId != null) {
                throw new IllegalArgumentException("scopeId must be omitted for COMPREHENSIVE assessments");
            }
            return new ResolvedScope(AssessmentScopeType.COMPREHENSIVE, null, null, null, null, "Comprehensive Assessment");
        }

        if (effectiveId == null) {
            throw new IllegalArgumentException("scopeId is required for scopeType=" + effectiveType);
        }

        return switch (effectiveType) {
            case ROLE -> {
                CareerRole role = careerRoleRepository.findById(effectiveId)
                        .orElseThrow(() -> new ResourceNotFoundException("ROLE_NOT_FOUND", "Career role not found"));
                yield new ResolvedScope(AssessmentScopeType.ROLE, role, null, null, null, role.getName());
            }
            case SKILL -> {
                Skill skill = skillRepository.findById(effectiveId)
                        .orElseThrow(() -> new ResourceNotFoundException("SKILL_NOT_FOUND", "Skill not found"));
                yield new ResolvedScope(AssessmentScopeType.SKILL, null, skill, null, null, skill.getName());
            }
            case TOPIC -> {
                SkillTopic topic = skillTopicRepository.findWithSkillByIdAndActiveTrue(effectiveId)
                        .orElseThrow(() -> new ResourceNotFoundException("TOPIC_NOT_FOUND", "Topic not found"));
                yield new ResolvedScope(AssessmentScopeType.TOPIC, null, null, topic, null, topic.getName());
            }
            case SUBTOPIC -> {
                SkillSubtopic subtopic = skillSubtopicRepository.findWithSkillAndTopicByIdAndActiveTrue(effectiveId)
                        .orElseThrow(() -> new ResourceNotFoundException("SUBTOPIC_NOT_FOUND", "Subtopic not found"));
                yield new ResolvedScope(AssessmentScopeType.SUBTOPIC, null, null, null, subtopic, subtopic.getName());
            }
            case TARGETED_REASSESSMENT -> throw new IllegalArgumentException(
                    "Start TARGETED_REASSESSMENT via POST /api/v1/reassessments/plans/{planId}/start");
            case COMPREHENSIVE -> throw new IllegalStateException("Unreachable");
        };
    }

    private List<Question> loadPublishedCandidates(ResolvedScope scope) {
        return switch (scope.scopeType()) {
            case COMPREHENSIVE, TARGETED_REASSESSMENT -> questionRepository.findByActiveTrueAndReviewStatusOrderBySkillIdAscIdAsc(
                    QuestionReviewStatus.PUBLISHED);
            case ROLE -> {
                List<UUID> skillIds = roleSkillRepository.findByIdRoleIdOrderByWeightDescSkillIdAsc(scope.role().getId())
                        .stream()
                        .map(rs -> rs.getId().getSkillId())
                        .toList();
                yield skillIds.isEmpty() ? List.of()
                        : questionRepository.findByActiveTrueAndReviewStatusAndSkillIdInOrderBySkillIdAscIdAsc(
                        QuestionReviewStatus.PUBLISHED, skillIds);
            }
            case SKILL -> questionRepository.findByActiveTrueAndReviewStatusAndSkillIdInOrderBySkillIdAscIdAsc(
                    QuestionReviewStatus.PUBLISHED, List.of(scope.skill().getId()));
            case TOPIC -> questionRepository.findByActiveTrueAndReviewStatusAndTopicIdOrderByIdAsc(
                    QuestionReviewStatus.PUBLISHED, scope.topic().getId());
            case SUBTOPIC -> questionRepository.findByActiveTrueAndReviewStatusAndSubtopicIdOrderByIdAsc(
                    QuestionReviewStatus.PUBLISHED, scope.subtopic().getId());
        };
    }

    private Map<UUID, GranularScoringService.SkillCoverageContext> buildSkillCoverageContext(
            List<AssessmentAnswer> answers) {
        Set<UUID> skillIds = answers.stream()
                .map(a -> a.getQuestion().getSkill().getId())
                .collect(Collectors.toSet());
        if (skillIds.isEmpty()) {
            return Map.of();
        }

        Map<UUID, Integer> topicCountBySkill = new HashMap<>();
        for (SkillTopic topic : skillTopicRepository.findBySkillIdInAndActiveTrueOrderBySkillIdAscDisplayOrderAsc(skillIds)) {
            topicCountBySkill.merge(topic.getSkill().getId(), 1, Integer::sum);
        }

        Map<UUID, Set<Difficulty>> difficultiesBySkill = new HashMap<>();
        Map<UUID, Integer> questionCountBySkill = new HashMap<>();
        for (Question q : questionRepository.findByActiveTrueAndReviewStatusAndSkillIdInOrderBySkillIdAscIdAsc(
                QuestionReviewStatus.PUBLISHED, skillIds)) {
            UUID sid = q.getSkill().getId();
            difficultiesBySkill.computeIfAbsent(sid, ignored -> EnumSet.noneOf(Difficulty.class))
                    .add(q.getDifficulty());
            questionCountBySkill.merge(sid, 1, Integer::sum);
        }

        Map<UUID, GranularScoringService.SkillCoverageContext> result = new HashMap<>();
        for (UUID skillId : skillIds) {
            result.put(skillId, new GranularScoringService.SkillCoverageContext(
                    topicCountBySkill.getOrDefault(skillId, 0),
                    difficultiesBySkill.getOrDefault(skillId, Set.of()).size(),
                    questionCountBySkill.getOrDefault(skillId, 0)
            ));
        }
        return result;
    }

    private Map<UUID, String> validateAndIndexSubmissions(List<SubmitAnswerItemDto> submitted,
                                                          List<AssessmentAnswer> assignedAnswers) {
        Map<UUID, Question> assignedQuestions = assignedAnswers.stream()
                .collect(Collectors.toMap(a -> a.getQuestion().getId(), AssessmentAnswer::getQuestion));

        Map<UUID, String> indexed = new HashMap<>();
        Set<UUID> seen = new HashSet<>();

        for (SubmitAnswerItemDto item : submitted) {
            if (!seen.add(item.questionId())) {
                throw new IllegalArgumentException("Duplicate answer submitted for question: " + item.questionId());
            }
            Question question = assignedQuestions.get(item.questionId());
            if (question == null) {
                throw new IllegalArgumentException("Question is not part of this assessment attempt: " + item.questionId());
            }

            String optionId = item.optionId() != null ? item.optionId().trim() : null;
            if (optionId != null && !optionId.isEmpty()) {
                boolean validOption = question.getOptions().stream()
                        .map(QuestionOption::id)
                        .anyMatch(optionId::equals);
                if (!validOption) {
                    throw new IllegalArgumentException("Invalid option '" + optionId + "' for question: " + item.questionId());
                }
                indexed.put(item.questionId(), optionId);
            }
        }
        return indexed;
    }

    private AssessmentAttemptResponse toAttemptResponse(
            AssessmentAttempt attempt,
            List<Question> questions,
            int availableQuestionCount,
            String coverageNotice) {
        List<AssessmentQuestionDto> questionDtos = questions.stream()
                .map(q -> new AssessmentQuestionDto(
                        q.getId(),
                        q.getSkill().getId(),
                        q.getSkill().getName(),
                        q.getDifficulty(),
                        q.getPrompt(),
                        q.getOptions().stream()
                                .map(o -> new QuestionOption(o.id(), o.text()))
                                .toList()
                ))
                .toList();

        String scopeLabel = resolveAttemptLabel(attempt);
        return new AssessmentAttemptResponse(
                attempt.getId(),
                attempt.getRole() != null ? attempt.getRole().getId() : null,
                attempt.getRole() != null ? attempt.getRole().getName() : scopeLabel,
                attempt.getScopeType(),
                attempt.resolveScopeId(),
                scopeLabel,
                attempt.getRequestedQuestionCount(),
                availableQuestionCount,
                coverageNotice,
                attempt.getStatus(),
                attempt.getStartedAt(),
                questionDtos
        );
    }

    private AssessmentResultResponse buildResultResponse(
            AssessmentAttempt attempt,
            List<AssessmentAnswer> answers,
            List<StudentSkillScore> skillScores,
            List<StudentTopicScore> topicScores,
            List<StudentSubtopicScore> subtopicScores) {
        int total = answers.size();
        int correct = (int) answers.stream().filter(a -> Boolean.TRUE.equals(a.getIsCorrect())).count();
        int unanswered = (int) answers.stream().filter(a -> a.getSelectedOptionId() == null).count();

        List<SkillScoreDto> skillDtos = skillScores.stream()
                .sorted(Comparator.comparing(s -> s.getSkill().getName()))
                .map(s -> new SkillScoreDto(
                        s.getSkill().getId(),
                        s.getSkill().getName(),
                        s.getScore(),
                        s.getQuestionCount(),
                        s.getEvidenceStatus()
                ))
                .toList();

        List<TopicScoreDto> topicDtos = topicScores.stream()
                .map(t -> new TopicScoreDto(
                        t.getTopic().getId(),
                        t.getSkill().getId(),
                        t.getTopic().getName(),
                        t.getScore(),
                        t.getQuestionCount(),
                        t.getCorrectCount(),
                        t.getEvidenceStatus()
                ))
                .toList();

        List<SubtopicScoreDto> subtopicDtos = subtopicScores.stream()
                .map(st -> new SubtopicScoreDto(
                        st.getSubtopic().getId(),
                        st.getTopic().getId(),
                        st.getSkill().getId(),
                        st.getSubtopic().getName(),
                        st.getScore(),
                        st.getQuestionCount(),
                        st.getCorrectCount(),
                        st.getEvidenceStatus()
                ))
                .toList();

        List<QuestionReviewDto> reviews = answers.stream()
                .map(a -> {
                    Question q = a.getQuestion();
                    return new QuestionReviewDto(
                            q.getId(),
                            q.getSkill().getId(),
                            q.getSkill().getName(),
                            q.getDifficulty(),
                            q.getPrompt(),
                            List.copyOf(q.getOptions()),
                            a.getSelectedOptionId(),
                            q.getCorrectOptionId(),
                            Boolean.TRUE.equals(a.getIsCorrect()),
                            a.getSelectedOptionId() == null,
                            q.getExplanation()
                    );
                })
                .toList();

        String scopeLabel = resolveAttemptLabel(attempt);
        TargetedOutcomeDto targetedOutcome = buildTargetedOutcome(attempt);
        return new AssessmentResultResponse(
                attempt.getId(),
                attempt.getRole() != null ? attempt.getRole().getId() : null,
                attempt.getRole() != null ? attempt.getRole().getName() : scopeLabel,
                attempt.getScopeType(),
                attempt.resolveScopeId(),
                scopeLabel,
                attempt.getStatus(),
                attempt.getStartedAt(),
                attempt.getSubmittedAt(),
                total,
                correct,
                unanswered,
                percentage(correct, total),
                skillDtos,
                topicDtos,
                subtopicDtos,
                reviews,
                targetedOutcome
        );
    }

    private TargetedOutcomeDto buildTargetedOutcome(AssessmentAttempt attempt) {
        if (attempt.getScopeType() != AssessmentScopeType.TARGETED_REASSESSMENT
                || attempt.getReassessmentPlan() == null) {
            return null;
        }
        UUID planId = attempt.getReassessmentPlan().getId();
        List<ReassessmentPlanTarget> targets = reassessmentPlanTargetRepository.findByPlanIdOrderByTargetOrderAsc(planId);
        if (targets.isEmpty()) {
            return null;
        }
        List<TargetedOutcomeDto.TargetedConceptOutcomeDto> targetDtos = new java.util.ArrayList<>(targets.size());
        int improvedCount = 0;
        int stalledCount = 0;
        int insufficientCount = 0;

        AdaptiveStrategyHistoryRepository historyRepo = strategyHistoryRepositoryProvider.getIfAvailable();
        List<AdaptiveStrategyHistory> planHistory = historyRepo != null
                ? historyRepo.findByUserIdOrderByCreatedAtDesc(attempt.getUser().getId()).stream()
                        .filter(h -> h.getSourceReassessmentPlan() != null && h.getSourceReassessmentPlan().getId().equals(planId))
                        .toList()
                : List.of();

        for (ReassessmentPlanTarget t : targets) {
            BigDecimal before = t.getBeforeProficiency();
            BigDecimal after = t.getAfterProficiency();
            com.evolvia.backend.assessment.dto.EvidenceStatus beforeStatus = t.getBeforeEvidenceStatus();
            com.evolvia.backend.assessment.dto.EvidenceStatus afterStatus = t.getAfterEvidenceStatus();
            BigDecimal delta = (before != null && after != null)
                    ? after.subtract(before).setScale(2, RoundingMode.HALF_UP)
                    : null;

            boolean comparableImprovement = (afterStatus == com.evolvia.backend.assessment.dto.EvidenceStatus.MEASURED
                    && beforeStatus == com.evolvia.backend.assessment.dto.EvidenceStatus.MEASURED
                    && delta != null
                    && delta.compareTo(BigDecimal.valueOf(5.00)) >= 0)
                    || (beforeStatus != com.evolvia.backend.assessment.dto.EvidenceStatus.MEASURED
                    && afterStatus == com.evolvia.backend.assessment.dto.EvidenceStatus.MEASURED
                    && after != null
                    && after.compareTo(BigDecimal.valueOf(70.00)) >= 0);

            boolean stalledProgress = afterStatus == com.evolvia.backend.assessment.dto.EvidenceStatus.MEASURED
                    && beforeStatus == com.evolvia.backend.assessment.dto.EvidenceStatus.MEASURED
                    && after != null
                    && after.compareTo(BigDecimal.valueOf(70.00)) < 0
                    && (delta == null || delta.compareTo(BigDecimal.valueOf(5.00)) < 0);

            String nextAction;
            if (afterStatus != com.evolvia.backend.assessment.dto.EvidenceStatus.MEASURED) {
                nextAction = "RECOMMEND_DIAGNOSTIC_ASSESSMENT";
                insufficientCount++;
            } else if (stalledProgress) {
                nextAction = "RECOMMEND_ADDITIONAL_LEARNING";
                stalledCount++;
            } else if (after != null && after.compareTo(BigDecimal.valueOf(70.00)) < 0) {
                nextAction = "RECOMMEND_LEARNING_AND_PRACTICE";
                if (comparableImprovement) {
                    improvedCount++;
                }
            } else {
                nextAction = "RECOMMEND_NEXT_CONCEPT";
                if (comparableImprovement) {
                    improvedCount++;
                }
            }

            AdaptiveStrategyHistory matchedHistory = planHistory.stream()
                    .filter(h -> h.getGranularity() == t.getGranularity() && h.conceptId().equals(t.conceptId()))
                    .findFirst()
                    .orElse(null);
            String prevStrategy = matchedHistory != null && matchedHistory.getPreviousStrategy() != null
                    ? matchedHistory.getPreviousStrategy().name() : null;
            String updatedStrategy = matchedHistory != null ? matchedHistory.getSelectedStrategy().name() : null;
            String strategyExplanation = matchedHistory != null && matchedHistory.getReasonParams() != null
                    && matchedHistory.getReasonParams().get("explanation") != null
                    ? String.valueOf(matchedHistory.getReasonParams().get("explanation"))
                    : null;

            targetDtos.add(new TargetedOutcomeDto.TargetedConceptOutcomeDto(
                    t.getGranularity(),
                    t.conceptId(),
                    t.conceptName(),
                    before,
                    beforeStatus,
                    after,
                    afterStatus,
                    delta,
                    comparableImprovement,
                    stalledProgress,
                    nextAction,
                    prevStrategy,
                    updatedStrategy,
                    strategyExplanation
            ));
        }

        String overallNextAction;
        String summary;
        if (stalledCount > 0) {
            overallNextAction = "RECOMMEND_ADDITIONAL_LEARNING";
            summary = String.format("%d concept(s) showed stalled progress (< 5.00 pts gain and still below 70%%); review learning resources before another reassessment.", stalledCount);
        } else if (insufficientCount == targetDtos.size()) {
            overallNextAction = "RECOMMEND_DIAGNOSTIC_ASSESSMENT";
            summary = "Evidence remains insufficient to confirm proficiency; gather additional independent evidence.";
        } else if (improvedCount > 0) {
            overallNextAction = "RECOMMEND_NEXT_CONCEPT";
            summary = String.format("Comparable improvement recorded on %d concept(s). Continue to the next priority concept or roadmap task.", improvedCount);
        } else {
            overallNextAction = "RECOMMEND_NEXT_CONCEPT";
            summary = "Targeted reassessment completed and longitudinal competency profiles updated.";
        }

        return new TargetedOutcomeDto(planId, targetDtos, overallNextAction, summary);
    }

    private String resolveAttemptLabel(AssessmentAttempt attempt) {
        return switch (attempt.getScopeType()) {
            case COMPREHENSIVE -> "Comprehensive Assessment";
            case ROLE -> attempt.getRole() != null ? attempt.getRole().getName() : "Career Role Assessment";
            case SKILL -> attempt.getTargetSkill() != null ? attempt.getTargetSkill().getName() : "Skill Assessment";
            case TOPIC -> attempt.getTargetTopic() != null ? attempt.getTargetTopic().getName() : "Topic Assessment";
            case SUBTOPIC -> attempt.getTargetSubtopic() != null ? attempt.getTargetSubtopic().getName() : "Subtopic Assessment";
            case TARGETED_REASSESSMENT -> "Targeted Reassessment";
        };
    }

    private void recordTargetedPlanOutcome(UUID userId, UUID planId, Instant completedAt) {
        ReassessmentPlan plan = reassessmentPlanRepository.findByIdAndUserIdForUpdate(planId, userId).orElse(null);
        if (plan == null) {
            return;
        }
        String version = competencyProperties.getAlgorithmVersion();
        Map<String, StudentCompetencyProfile> byKey = new HashMap<>();
        for (StudentCompetencyProfile p : competencyProfileRepository.findByUserIdAndAlgorithmVersionAndIsActiveTrue(userId, version)) {
            byKey.put(p.getGranularity().name() + ":" + p.conceptId(), p);
        }
        List<ReassessmentPlanTarget> targets = reassessmentPlanTargetRepository.findByPlanIdOrderByTargetOrderAsc(planId);
        for (ReassessmentPlanTarget t : targets) {
            StudentCompetencyProfile p = byKey.get(t.getGranularity().name() + ":" + t.conceptId());
            if (p != null) {
                t.recordAfterOutcome(p.getProficiencyScore(), p.getEvidenceStatus());
            }
        }
        reassessmentPlanTargetRepository.saveAll(targets);
        plan.markCompleted(completedAt);
        reassessmentPlanRepository.save(plan);
        AdaptiveLearningService adaptiveService = adaptiveLearningServiceProvider.getIfAvailable();
        if (adaptiveService != null) {
            adaptiveService.recordReassessmentCycleOutcome(userId, plan, targets);
        }
    }

    private BigDecimal percentage(int correct, int total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(correct * 100.0 / total).setScale(2, RoundingMode.HALF_UP);
    }
}
