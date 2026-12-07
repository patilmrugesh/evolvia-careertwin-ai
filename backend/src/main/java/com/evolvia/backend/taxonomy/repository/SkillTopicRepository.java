package com.evolvia.backend.taxonomy.repository;

import com.evolvia.backend.taxonomy.entity.SkillTopic;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SkillTopicRepository extends JpaRepository<SkillTopic, UUID> {

    List<SkillTopic> findByActiveTrueOrderBySkillIdAscDisplayOrderAsc();

    List<SkillTopic> findBySkillIdAndActiveTrueOrderByDisplayOrderAsc(UUID skillId);

    List<SkillTopic> findBySkillIdInAndActiveTrueOrderBySkillIdAscDisplayOrderAsc(Collection<UUID> skillIds);

    @EntityGraph(attributePaths = {"skill"})
    Optional<SkillTopic> findWithSkillByIdAndActiveTrue(UUID id);

    long countByActiveTrue();

    long countBySkillIdAndActiveTrue(UUID skillId);
}
