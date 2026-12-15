package com.evolvia.backend.adaptive.repository;

import com.evolvia.backend.adaptive.entity.DiscoveredResource;
import com.evolvia.backend.adaptive.entity.ProviderCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DiscoveredResourceRepository extends JpaRepository<DiscoveredResource, UUID> {

    Optional<DiscoveredResource> findByCanonicalUrlHash(String canonicalUrlHash);

    List<DiscoveredResource> findByProviderCodeAndActiveTrueAndExpiresAtAfter(ProviderCode providerCode, Instant now);
}
