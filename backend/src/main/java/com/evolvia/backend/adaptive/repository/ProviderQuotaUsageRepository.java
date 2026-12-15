package com.evolvia.backend.adaptive.repository;

import com.evolvia.backend.adaptive.entity.ProviderQuotaUsage;
import com.evolvia.backend.adaptive.entity.ProviderQuotaUsageId;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProviderQuotaUsageRepository extends JpaRepository<ProviderQuotaUsage, ProviderQuotaUsageId> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT q FROM ProviderQuotaUsage q WHERE q.id = :id")
    Optional<ProviderQuotaUsage> findByIdForUpdate(@Param("id") ProviderQuotaUsageId id);
}
