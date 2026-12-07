package com.evolvia.backend.competency.repository;

import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.entity.StudentCompetencyEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface StudentCompetencyEventRepository extends JpaRepository<StudentCompetencyEvent, UUID> {

    @EntityGraph(attributePaths = {"profile", "profile.skill", "profile.topic", "profile.subtopic"})
    Page<StudentCompetencyEvent> findByProfileUserIdAndAlgorithmVersionOrderByCreatedAtDescIdDesc(
            UUID userId, String algorithmVersion, Pageable pageable);

    @EntityGraph(attributePaths = {"profile", "profile.skill", "profile.topic", "profile.subtopic"})
    Page<StudentCompetencyEvent> findByProfileUserIdAndAlgorithmVersionAndProfileGranularityOrderByCreatedAtDescIdDesc(
            UUID userId, String algorithmVersion, ConceptGranularity granularity, Pageable pageable);

    @EntityGraph(attributePaths = {"profile", "profile.skill", "profile.topic", "profile.subtopic"})
    List<StudentCompetencyEvent> findTop20ByProfileIdOrderByCreatedAtDescIdDesc(UUID profileId);

    @Modifying
    @Query("DELETE FROM StudentCompetencyEvent e WHERE e.profile.user.id = :userId AND e.algorithmVersion = :algorithmVersion")
    void deleteByUserIdAndAlgorithmVersion(@Param("userId") UUID userId, @Param("algorithmVersion") String algorithmVersion);
}
