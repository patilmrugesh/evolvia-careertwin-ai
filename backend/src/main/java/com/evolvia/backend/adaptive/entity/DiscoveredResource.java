package com.evolvia.backend.adaptive.entity;

import com.evolvia.backend.roadmap.entity.ResourceDifficulty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "discovered_resources")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class DiscoveredResource {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "canonical_url_hash", nullable = false, unique = true, length = 64)
    private String canonicalUrlHash;

    @Column(name = "canonical_url", nullable = false, columnDefinition = "TEXT")
    private String canonicalUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider_code", nullable = false, length = 32)
    private ProviderCode providerCode;

    @Column(name = "external_id", length = 200)
    private String externalId;

    @Column(name = "title", nullable = false, length = 300)
    private String title;

    @Column(name = "summary", columnDefinition = "TEXT")
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 40)
    private DiscoveredResourceType resourceType;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", length = 20)
    private ResourceDifficulty difficulty;

    @Column(name = "estimated_minutes")
    private Integer estimatedMinutes;

    @Column(name = "metadata_verified", nullable = false)
    private boolean metadataVerified;

    @Column(name = "attribution_text", nullable = false, length = 300)
    private String attributionText;

    @Column(name = "license_name", length = 120)
    private String licenseName;

    @Column(name = "etag", length = 200)
    private String etag;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (fetchedAt == null) {
            fetchedAt = Instant.now();
        }
    }

    public void refresh(String title, String summary, String etag, Instant fetchedAt, Instant expiresAt) {
        this.title = title;
        this.summary = summary;
        this.etag = etag;
        this.fetchedAt = fetchedAt;
        this.expiresAt = expiresAt;
        this.active = true;
    }
}
