package com.evolvia.backend.skillgap;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.dto.ResolvedSkillCompetency;
import com.evolvia.backend.assessment.service.CompetencyResolutionService;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.RoleSkill;
import com.evolvia.backend.career.entity.RoleSkillId;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.RoleSkillRepository;
import com.evolvia.backend.skillgap.dto.RoleEvidenceStatus;
import com.evolvia.backend.skillgap.dto.SkillGapStatus;
import com.evolvia.backend.skillgap.service.RoleEvaluationResult;
import com.evolvia.backend.skillgap.service.SkillGapService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class SkillGapServiceUnitTest {

    @Mock private CareerRoleRepository careerRoleRepository;
    @Mock private RoleSkillRepository roleSkillRepository;
    @Mock private CompetencyResolutionService competencyResolutionService;

    @InjectMocks
    private SkillGapService skillGapService;

    private final CareerRole role = CareerRole.builder()
            .id(UUID.fromString("11111111-1111-1111-1111-111111111101"))
            .name("Full Stack Developer")
            .description("Full stack role")
            .build();

    private final Skill java = Skill.builder()
            .id(UUID.fromString("22222222-2222-2222-2222-222222222201"))
            .name("Java")
            .category("Backend")
            .build();

    private final Skill sql = Skill.builder()
            .id(UUID.fromString("22222222-2222-2222-2222-222222222205"))
            .name("SQL")
            .category("Databases")
            .build();

    @Test
    @DisplayName("Perfect match and scores exceeding required levels cap achievement at 100%")
    void evaluateRole_exceedingRequiredLevel_capsAt100() {
        List<RoleSkill> roleSkills = List.of(
                roleSkill(java, "75.00", "60.00"),
                roleSkill(sql, "70.00", "40.00")
        );

        Map<UUID, ResolvedSkillCompetency> measured = Map.of(
                java.getId(), measured(java, "100.00"),
                sql.getId(), measured(sql, "70.00")
        );

        RoleEvaluationResult res = skillGapService.evaluateRole(role, roleSkills, measured);

        assertEquals(new BigDecimal("100.00"), res.measuredMatch());
        assertEquals(new BigDecimal("100.00"), res.assessmentCoverage());
        assertEquals(RoleEvidenceStatus.SUFFICIENT_EVIDENCE, res.evidenceStatus());
        assertTrue(res.eligibleForRanking());
        assertEquals(2, res.requirementMetCount());
        assertEquals(0, res.needsImprovementCount());
        res.skills().forEach(s -> {
            assertEquals(SkillGapStatus.REQUIREMENT_MET, s.status());
            assertEquals(new BigDecimal("0.00"), s.gap());
            assertEquals(new BigDecimal("0.00"), s.priority());
        });
    }

    @Test
    @DisplayName("All measured scores equal to zero produce 0.00 match with 100% coverage and full gaps")
    void evaluateRole_allMeasuredZero_distinctFromUnknown() {
        List<RoleSkill> roleSkills = List.of(
                roleSkill(java, "75.00", "60.00"),
                roleSkill(sql, "80.00", "40.00")
        );

        Map<UUID, ResolvedSkillCompetency> measured = Map.of(
                java.getId(), measured(java, "0.00"),
                sql.getId(), measured(sql, "0.00")
        );

        RoleEvaluationResult res = skillGapService.evaluateRole(role, roleSkills, measured);

        assertEquals(new BigDecimal("0.00"), res.measuredMatch());
        assertEquals(new BigDecimal("100.00"), res.assessmentCoverage());
        assertEquals(RoleEvidenceStatus.SUFFICIENT_EVIDENCE, res.evidenceStatus());
        assertEquals(2, res.needsImprovementCount());
        assertEquals(0, res.unassessedCount());

        // Java has weight 60 and full gap -> priority = 60 * 75 / 75 = 60.00
        assertEquals("Java", res.skills().get(0).skillName());
        assertEquals(new BigDecimal("75.00"), res.skills().get(0).gap());
        assertEquals(new BigDecimal("60.00"), res.skills().get(0).priority());
    }

    @Test
    @DisplayName("Coverage threshold boundary: 60% is SUFFICIENT_EVIDENCE, 40% is INSUFFICIENT_EVIDENCE")
    void evaluateRole_coverageThresholdBoundary() {
        List<RoleSkill> roleSkills = List.of(
                roleSkill(java, "75.00", "60.00"),
                roleSkill(sql, "70.00", "40.00")
        );

        // 60% coverage (Java measured, SQL unknown) -> SUFFICIENT_EVIDENCE
        RoleEvaluationResult at60 = skillGapService.evaluateRole(
                role, roleSkills, Map.of(java.getId(), measured(java, "75.00"))
        );
        assertEquals(new BigDecimal("60.00"), at60.assessmentCoverage());
        assertEquals(new BigDecimal("100.00"), at60.measuredMatch());
        assertEquals(new BigDecimal("60.00"), at60.coverageAdjustedScore());
        assertTrue(at60.eligibleForRanking());
        assertEquals(RoleEvidenceStatus.SUFFICIENT_EVIDENCE, at60.evidenceStatus());

        // SQL should be UNKNOWN with null gap and priority
        var sqlGap = at60.skills().stream().filter(s -> s.skillId().equals(sql.getId())).findFirst().orElseThrow();
        assertEquals(SkillGapStatus.UNKNOWN, sqlGap.status());
        assertNull(sqlGap.measuredScore());
        assertNull(sqlGap.gap());
        assertNull(sqlGap.priority());

        // 40% coverage (SQL measured, Java unknown) -> INSUFFICIENT_EVIDENCE
        RoleEvaluationResult at40 = skillGapService.evaluateRole(
                role, roleSkills, Map.of(sql.getId(), measured(sql, "70.00"))
        );
        assertEquals(new BigDecimal("40.00"), at40.assessmentCoverage());
        assertFalse(at40.eligibleForRanking());
        assertEquals(RoleEvidenceStatus.INSUFFICIENT_EVIDENCE, at40.evidenceStatus());
    }

    @Test
    @DisplayName("Invalid catalogue configuration throws IllegalStateException")
    void evaluateRole_invalidCatalogue_throwsIllegalState() {
        assertThrows(IllegalStateException.class,
                () -> skillGapService.evaluateRole(role, List.of(), Map.of()));

        assertThrows(IllegalStateException.class,
                () -> skillGapService.evaluateRole(role, List.of(roleSkill(java, "0.00", "100.00")), Map.of()));

        assertThrows(IllegalStateException.class,
                () -> skillGapService.evaluateRole(role, List.of(roleSkill(java, "70.00", "0.00")), Map.of()));
    }

    private RoleSkill roleSkill(Skill skill, String required, String weight) {
        return RoleSkill.builder()
                .id(new RoleSkillId(role.getId(), skill.getId()))
                .role(role)
                .skill(skill)
                .requiredLevel(new BigDecimal(required))
                .weight(new BigDecimal(weight))
                .build();
    }

    private ResolvedSkillCompetency measured(Skill skill, String score) {
        return new ResolvedSkillCompetency(
                skill.getId(),
                skill.getName(),
                EvidenceStatus.MEASURED,
                new BigDecimal(score),
                UUID.randomUUID(),
                Instant.now(),
                6
        );
    }
}

