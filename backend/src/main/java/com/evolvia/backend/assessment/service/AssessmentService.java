package com.evolvia.backend.assessment.service;

import com.evolvia.backend.assessment.dto.AssessmentAttemptResponse;
import com.evolvia.backend.assessment.dto.AssessmentHistoryItemResponse;
import com.evolvia.backend.assessment.dto.AssessmentQuestionDto;
import com.evolvia.backend.assessment.dto.AssessmentResultResponse;
import com.evolvia.backend.assessment.dto.QuestionReviewDto;
import com.evolvia.backend.assessment.dto.SkillScoreDto;
import com.evolvia.backend.assessment.dto.StartAssessmentRequest;
import com.evolvia.backend.assessment.dto.SubmitAnswerItemDto;
import com.evolvia.backend.assessment.dto.SubmitAssessmentRequest;
import com.evolvia.backend.assessment.entity.AssessmentAnswer;
import com.evolvia.backend.assessment.entity.AssessmentAnswerId;
import com.evolvia.backend.assessment.entity.AssessmentAttempt;
import com.evolvia.backend.assessment.entity.AttemptStatus;
import com.evolvia.backend.assessment.entity.Question;
import com.evolvia.backend.assessment.entity.QuestionOption;
import com.evolvia.backend.assessment.entity.StudentSkillScore;
import com.evolvia.backend.assessment.entity.StudentSkillScoreId;
import com.evolvia.backend.assessment.repository.AssessmentAnswerRepository;
import com.evolvia.backend.assessment.repository.AssessmentAttemptRepository;
import com.evolvia.backend.assessment.repository.QuestionRepository;
import com.evolvia.backend.assessment.repository.StudentSkillScoreRepository;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.RoleSkill;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.RoleSkillRepository;
import com.evolvia.backend.common.exception.ConflictException;
import com.evolvia.backend.common.exception.ResourceNotFoundException;
import com.evolvia.backend.profile.repository.StudentProfileRepository;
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
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Deterministic server-side assessment engine.
 *
 * <p>Key invariants:
 * <ul>
 *   <li>Requires an existing student profile before starting an assessment.</li>
 *   <li>Assigns questions on start by persisting {@link AssessmentAnswer} rows.</li>
 *   <li>Never exposes {@code correctOptionId} or {@code explanation} while an
 *       attempt is {@code STARTED}.</li>
 *   <li>Uses pessimistic write locking on submit to prevent duplicate submissions.</li>
 *   <li>Computes per-skill scores as {@code 100 * correct / totalForSkill}
 *       (scale 2, HALF_UP); unanswered questions count as incorrect.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class AssessmentService {

    private final AssessmentAttemptRepository attemptRepository;
    private final AssessmentAnswerRepository answerRepository;
    private final StudentSkillScoreRepository skillScoreRepository;
    private final QuestionRepository questionRepository;
    private final CareerRoleRepository careerRoleRepository;
    private final RoleSkillRepository roleSkillRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;

    @Transactional
    public AssessmentAttemptResponse startAssessment(UUID userId, StartAssessmentRequest request) {
        if (!studentProfileRepository.existsById(userId)) {
            throw new ConflictException("PROFILE_REQUIRED", "Complete your student profile before starting an assessment");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "Authenticated user not found"));

        CareerRole role = resolveRole(request);
        List<Question> questions = selectQuestions(role);
        if (questions.isEmpty()) {
            throw new ConflictException("NO_QUESTIONS_AVAILABLE", "No active questions are available for this assessment");
        }

        AssessmentAttempt attempt = attemptRepository.save(
                AssessmentAttempt.builder()
                        .user(user)
                        .role(role)
                        .status(AttemptStatus.STARTED)
                        .build()
        );

        List<AssessmentAnswer> initialAnswers = questions.stream()
                .map(q -> AssessmentAnswer.builder()
                        .id(new AssessmentAnswerId(attempt.getId(), q.getId()))
                        .attempt(attempt)
                        .question(q)
                        .build())
                .toList();
        answerRepository.saveAll(initialAnswers);

        return toAttemptResponse(attempt, questions);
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

        return toAttemptResponse(attempt, questions);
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

        List<StudentSkillScore> savedScores = computeAndSaveSkillScores(attempt, assignedAnswers);

        attempt.markSubmitted(Instant.now());
        attemptRepository.save(attempt);

        return buildResultResponse(attempt, assignedAnswers, savedScores);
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
        List<StudentSkillScore> scores = skillScoreRepository.findByIdAttemptIdOrderBySkillNameAsc(attemptId);

        return buildResultResponse(attempt, answers, scores);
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
                            s.getQuestionCount()
                    ))
                    .toList();

            return new AssessmentHistoryItemResponse(
                    attempt.getId(),
                    attempt.getRole() != null ? attempt.getRole().getId() : null,
                    attempt.getRole() != null ? attempt.getRole().getName() : "Comprehensive Assessment",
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

    private CareerRole resolveRole(StartAssessmentRequest request) {
        if (request == null || request.roleId() == null) {
            return null;
        }
        return careerRoleRepository.findById(request.roleId())
                .orElseThrow(() -> new ResourceNotFoundException("ROLE_NOT_FOUND", "Career role not found"));
    }

    private List<Question> selectQuestions(CareerRole role) {
        if (role == null) {
            return questionRepository.findByActiveTrueOrderBySkillIdAscIdAsc();
        }
        List<UUID> skillIds = roleSkillRepository.findByIdRoleIdOrderByWeightDescSkillIdAsc(role.getId())
                .stream()
                .map(RoleSkill::getId)
                .map(id -> id.getSkillId())
                .toList();
        if (skillIds.isEmpty()) {
            return List.of();
        }
        return questionRepository.findByActiveTrueAndSkillIdInOrderBySkillIdAscIdAsc(skillIds);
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

    private List<StudentSkillScore> computeAndSaveSkillScores(AssessmentAttempt attempt,
                                                              List<AssessmentAnswer> assignedAnswers) {
        Map<UUID, List<AssessmentAnswer>> bySkill = new LinkedHashMap<>();
        for (AssessmentAnswer answer : assignedAnswers) {
            bySkill.computeIfAbsent(answer.getQuestion().getSkill().getId(), k -> new ArrayList<>()).add(answer);
        }

        List<StudentSkillScore> scores = bySkill.values().stream()
                .map(skillAnswers -> {
                    Skill skill = skillAnswers.getFirst().getQuestion().getSkill();
                    int total = skillAnswers.size();
                    int correct = (int) skillAnswers.stream()
                            .filter(a -> Boolean.TRUE.equals(a.getIsCorrect()))
                            .count();
                    return StudentSkillScore.builder()
                            .id(new StudentSkillScoreId(attempt.getId(), skill.getId()))
                            .attempt(attempt)
                            .skill(skill)
                            .score(percentage(correct, total))
                            .questionCount(total)
                            .build();
                })
                .sorted(Comparator.comparing(s -> s.getSkill().getName()))
                .toList();

        return skillScoreRepository.saveAll(scores);
    }

    private AssessmentAttemptResponse toAttemptResponse(AssessmentAttempt attempt, List<Question> questions) {
        List<AssessmentQuestionDto> questionDtos = questions.stream()
                .map(q -> new AssessmentQuestionDto(
                        q.getId(),
                        q.getSkill().getId(),
                        q.getSkill().getName(),
                        q.getDifficulty(),
                        q.getPrompt(),
                        List.copyOf(q.getOptions())
                ))
                .toList();

        return new AssessmentAttemptResponse(
                attempt.getId(),
                attempt.getRole() != null ? attempt.getRole().getId() : null,
                attempt.getRole() != null ? attempt.getRole().getName() : "Comprehensive Assessment",
                attempt.getStatus(),
                attempt.getStartedAt(),
                questionDtos
        );
    }

    private AssessmentResultResponse buildResultResponse(AssessmentAttempt attempt,
                                                         List<AssessmentAnswer> answers,
                                                         List<StudentSkillScore> scores) {
        int total = answers.size();
        int correct = (int) answers.stream().filter(a -> Boolean.TRUE.equals(a.getIsCorrect())).count();
        int unanswered = (int) answers.stream().filter(a -> a.getSelectedOptionId() == null).count();

        List<SkillScoreDto> skillDtos = scores.stream()
                .sorted(Comparator.comparing(s -> s.getSkill().getName()))
                .map(s -> new SkillScoreDto(
                        s.getSkill().getId(),
                        s.getSkill().getName(),
                        s.getScore(),
                        s.getQuestionCount()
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

        return new AssessmentResultResponse(
                attempt.getId(),
                attempt.getRole() != null ? attempt.getRole().getId() : null,
                attempt.getRole() != null ? attempt.getRole().getName() : "Comprehensive Assessment",
                attempt.getStatus(),
                attempt.getStartedAt(),
                attempt.getSubmittedAt(),
                total,
                correct,
                unanswered,
                percentage(correct, total),
                skillDtos,
                reviews
        );
    }

    private BigDecimal percentage(int correct, int total) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(correct * 100.0 / total).setScale(2, RoundingMode.HALF_UP);
    }
}

