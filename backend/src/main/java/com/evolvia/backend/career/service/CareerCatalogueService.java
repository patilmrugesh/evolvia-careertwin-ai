package com.evolvia.backend.career.service;

import com.evolvia.backend.assessment.repository.QuestionRepository;
import com.evolvia.backend.career.dto.CareerRoleResponse;
import com.evolvia.backend.career.dto.CareerSkillSummaryResponse;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.RoleSkill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.RoleSkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Read-only service for the curated career role and skill catalogue.
 */
@Service
@RequiredArgsConstructor
public class CareerCatalogueService {

    private final CareerRoleRepository careerRoleRepository;
    private final RoleSkillRepository roleSkillRepository;
    private final QuestionRepository questionRepository;

    @Transactional(readOnly = true)
    public List<CareerRoleResponse> listCareerRoles() {
        List<CareerRole> roles = careerRoleRepository.findAllByOrderByNameAsc();
        Map<UUID, List<RoleSkill>> skillsByRole = roleSkillRepository
                .findAllByOrderByIdRoleIdAscWeightDescSkillIdAsc()
                .stream()
                .collect(Collectors.groupingBy(rs -> rs.getId().getRoleId()));

        return roles.stream().map(role -> {
            List<RoleSkill> roleSkills = skillsByRole.getOrDefault(role.getId(), List.of());
            List<UUID> skillIds = roleSkills.stream().map(rs -> rs.getId().getSkillId()).toList();
            long questionCount = skillIds.isEmpty() ? 0 : questionRepository.countByActiveTrueAndSkillIdIn(skillIds);

            List<CareerSkillSummaryResponse> summaries = roleSkills.stream()
                    .map(rs -> new CareerSkillSummaryResponse(
                            rs.getSkill().getId(),
                            rs.getSkill().getName(),
                            rs.getSkill().getCategory(),
                            rs.getWeight(),
                            rs.getRequiredLevel()
                    ))
                    .toList();

            return new CareerRoleResponse(
                    role.getId(),
                    role.getName(),
                    role.getDescription(),
                    questionCount,
                    summaries
            );
        }).toList();
    }
}

