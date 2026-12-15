package com.evolvia.backend.adaptive.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "provider_quota_usage")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class ProviderQuotaUsage {

    @EmbeddedId
    private ProviderQuotaUsageId id;

    @Column(name = "units_used", nullable = false)
    private int unitsUsed;

    @Column(name = "daily_limit", nullable = false)
    private int dailyLimit;

    @Column(name = "backoff_until")
    private Instant backoffUntil;

    public boolean canReserve(int units, Instant now) {
        if (backoffUntil != null && backoffUntil.isAfter(now)) {
            return false;
        }
        return unitsUsed + units <= dailyLimit;
    }

    public void reserve(int units) {
        this.unitsUsed += units;
    }

    public void applyBackoff(Instant until) {
        this.backoffUntil = until;
    }
}
