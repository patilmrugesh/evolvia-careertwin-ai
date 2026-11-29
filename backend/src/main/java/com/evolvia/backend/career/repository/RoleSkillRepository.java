package com.evolvia.backend.career.repository;

import com.evolvia.backend.career.entity.RoleSkill;
import com.evolvia.backend.career.entity.RoleSkillId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RoleSkillRepository extends JpaRepository<RoleSkill, RoleSkillId> {

    @EntityGraph(attributePaths = {"skill"})
    List<RoleSkill> findByIdRoleIdOrderByWeightDescSkillIdAsc(UUID roleId);

    @EntityGraph(attributePaths = {"skill"})
    List<RoleSkill> findAllByOrderByIdRoleIdAscWeightDescSkillIdAsc();
}

