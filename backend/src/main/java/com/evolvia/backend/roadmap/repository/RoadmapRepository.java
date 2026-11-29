package com.evolvia.backend.roadmap.repository;

import com.evolvia.backend.roadmap.entity.Roadmap;
import com.evolvia.backend.roadmap.entity.RoadmapStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoadmapRepository extends JpaRepository<Roadmap, UUID> {

    @EntityGraph(attributePaths = {"role"})
    List<Roadmap> findByUserIdOrderByGeneratedAtDesc(UUID userId);

    @EntityGraph(attributePaths = {"role"})
    Optional<Roadmap> findByIdAndUserId(UUID id, UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Roadmap r JOIN FETCH r.role WHERE r.user.id = :userId AND r.role.id = :roleId AND r.status = :status")
    Optional<Roadmap> findActiveForUpdate(@Param("userId") UUID userId,
                                          @Param("roleId") UUID roleId,
                                          @Param("status") RoadmapStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Roadmap r JOIN FETCH r.role WHERE r.id = :id AND r.user.id = :userId")
    Optional<Roadmap> findByIdAndUserIdForUpdate(@Param("id") UUID id, @Param("userId") UUID userId);

    @EntityGraph(attributePaths = {"role"})
    Optional<Roadmap> findFirstByUserIdAndStatusOrderByGeneratedAtDesc(UUID userId, RoadmapStatus status);
}

