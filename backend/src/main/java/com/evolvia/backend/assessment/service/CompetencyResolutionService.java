package com.evolvia.backend.assessment.service;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.dto.ResolvedSkillCompetency;
import com.evolvia.backend.assessment.entity.StudentSkillScore;
import com.evolvia.backend.assessment.repository.StudentSkillScoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Resolves the latest validated competency score per skill for a student
 * across all SUBMITTED assessment attempts.
 *
 * <p>Design invariants:
 * <ul>
 *   <li>Uses a single JOIN FETCH query ordered by {@code submittedAt DESC, attempt.id DESC}
 *       to prevent N+1 queries and ensure deterministic tie-breaking.</li>
 *   <li>Ignores STARTED/incomplete attempts.</li>
 *   <li>Preserves measured 0.00 scores as {@link EvidenceStatus#MEASURED}; unassessed
 *       skills resolve as {@link EvidenceStatus#UNKNOWN}.</li>
 *   <li>Never treats self-reported profile skills as validated competencies.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class CompetencyResolutionService {

    private final StudentSkillScoreRepository skillScoreRepository;

    @Transactional(readOnly = true)
    public Map<UUID, ResolvedSkillCompetency> resolveLatestBySkill(UUID userId) {
        List<StudentSkillScore> allSubmitted = skillScoreRepository.findSubmittedScoresForUserOrderByLatest(userId);
        Map<UUID, ResolvedSkillCompetency> latestBySkill = new LinkedHashMap<>();

        for (StudentSkillScore entry : allSubmitted) {
            UUID skillId = entry.getSkill().getId();
            latestBySkill.putIfAbsent(
                    skillId,
                    new ResolvedSkillCompetency(
                            skillId,
                            entry.getSkill().getName(),
                            EvidenceStatus.MEASURED,
                            entry.getScore(),
                            entry.getAttempt().getId(),
                            entry.getAttempt().getSubmittedAt(),
                            entry.getQuestionCount()
                    )
            );
        }

        return latestBySkill;
    }
}

