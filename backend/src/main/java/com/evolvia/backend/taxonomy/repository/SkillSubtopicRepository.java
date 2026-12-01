package com.evolvia.backend.taxonomy.repository;

import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SkillSubtopicRepository extends JpaRepository<SkillSubtopic, UUID> {

    List<SkillSubtopic> findByActiveTrueOrderByTopicIdAscDisplayOrderAsc();

    List<SkillSubtopic> findBySkillIdAndActiveTrueOrderByTopicIdAscDisplayOrderAsc(UUID skillId);

    List<SkillSubtopic> findByTopicIdAndActiveTrueOrderByDisplayOrderAsc(UUID topicId);

    List<SkillSubtopic> findBySkillIdInAndActiveTrueOrderByTopicIdAscDisplayOrderAsc(Collection<UUID> skillIds);

    @EntityGraph(attributePaths = {"skill", "topic"})
    Optional<SkillSubtopic> findWithSkillAndTopicByIdAndActiveTrue(UUID id);

    long countByActiveTrue();
}
