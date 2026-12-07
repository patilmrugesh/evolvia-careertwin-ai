package com.evolvia.backend.competency.repository;

import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.entity.StudentCompetencyProfile;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentCompetencyProfileRepository extends JpaRepository<StudentCompetencyProfile, UUID> {

    @EntityGraph(attributePaths = {"skill", "topic", "subtopic"})
    List<StudentCompetencyProfile> findByUserIdAndAlgorithmVersionAndIsActiveTrue(UUID userId, String algorithmVersion);

    @EntityGraph(attributePaths = {"skill"})
    List<StudentCompetencyProfile> findByUserIdAndAlgorithmVersionAndIsActiveTrueAndGranularityOrderBySkillNameAsc(
            UUID userId, String algorithmVersion, ConceptGranularity granularity);

    @EntityGraph(attributePaths = {"skill"})
    Optional<StudentCompetencyProfile> findByUserIdAndAlgorithmVersionAndIsActiveTrueAndGranularityAndSkillId(
            UUID userId, String algorithmVersion, ConceptGranularity granularity, UUID skillId);

    @EntityGraph(attributePaths = {"topic", "topic.skill"})
    List<StudentCompetencyProfile> findByUserIdAndAlgorithmVersionAndIsActiveTrueAndGranularityAndTopicSkillId(
            UUID userId, String algorithmVersion, ConceptGranularity granularity, UUID skillId);

    @EntityGraph(attributePaths = {"topic"})
    Optional<StudentCompetencyProfile> findByUserIdAndAlgorithmVersionAndIsActiveTrueAndGranularityAndTopicId(
            UUID userId, String algorithmVersion, ConceptGranularity granularity, UUID topicId);

    @EntityGraph(attributePaths = {"subtopic", "subtopic.topic"})
    List<StudentCompetencyProfile> findByUserIdAndAlgorithmVersionAndIsActiveTrueAndGranularityAndSubtopicTopicId(
            UUID userId, String algorithmVersion, ConceptGranularity granularity, UUID topicId);

    @EntityGraph(attributePaths = {"subtopic"})
    Optional<StudentCompetencyProfile> findByUserIdAndAlgorithmVersionAndIsActiveTrueAndGranularityAndSubtopicId(
            UUID userId, String algorithmVersion, ConceptGranularity granularity, UUID subtopicId);

    @Modifying
    @Query("DELETE FROM StudentCompetencyProfile p WHERE p.user.id = :userId AND p.algorithmVersion = :algorithmVersion")
    void deleteByUserIdAndAlgorithmVersion(@Param("userId") UUID userId, @Param("algorithmVersion") String algorithmVersion);

    @Modifying
    @Query("UPDATE StudentCompetencyProfile p SET p.isActive = false WHERE p.user.id = :userId AND p.algorithmVersion <> :algorithmVersion AND p.isActive = true")
    void deactivateOtherVersionsForUser(@Param("userId") UUID userId, @Param("algorithmVersion") String algorithmVersion);

    @Modifying
    @Query("UPDATE StudentCompetencyProfile p SET p.isActive = true WHERE p.user.id = :userId AND p.algorithmVersion = :algorithmVersion AND p.isActive = false")
    void activateVersionForUser(@Param("userId") UUID userId, @Param("algorithmVersion") String algorithmVersion);
}
