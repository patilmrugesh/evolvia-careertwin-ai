package com.evolvia.backend.competency.repository;

import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.entity.StudentCompetencyProfile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentCompetencyProfileRepository extends JpaRepository<StudentCompetencyProfile, UUID> {

    @EntityGraph(attributePaths = {"skill", "topic", "subtopic"})
    List<StudentCompetencyProfile> findByUserId(UUID userId);

    @EntityGraph(attributePaths = {"skill"})
    List<StudentCompetencyProfile> findByUserIdAndGranularityOrderBySkillNameAsc(UUID userId, ConceptGranularity granularity);

    @EntityGraph(attributePaths = {"skill"})
    Optional<StudentCompetencyProfile> findByUserIdAndGranularityAndSkillId(UUID userId, ConceptGranularity granularity, UUID skillId);

    @EntityGraph(attributePaths = {"topic", "topic.skill"})
    List<StudentCompetencyProfile> findByUserIdAndGranularityAndTopicSkillId(UUID userId, ConceptGranularity granularity, UUID skillId);

    @EntityGraph(attributePaths = {"topic"})
    Optional<StudentCompetencyProfile> findByUserIdAndGranularityAndTopicId(UUID userId, ConceptGranularity granularity, UUID topicId);

    @EntityGraph(attributePaths = {"subtopic", "subtopic.topic"})
    List<StudentCompetencyProfile> findByUserIdAndGranularityAndSubtopicTopicId(UUID userId, ConceptGranularity granularity, UUID topicId);

    @EntityGraph(attributePaths = {"subtopic"})
    Optional<StudentCompetencyProfile> findByUserIdAndGranularityAndSubtopicId(UUID userId, ConceptGranularity granularity, UUID subtopicId);

    void deleteByUserId(UUID userId);
}
