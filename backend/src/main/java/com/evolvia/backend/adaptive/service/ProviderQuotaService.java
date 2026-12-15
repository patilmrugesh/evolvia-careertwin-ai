package com.evolvia.backend.adaptive.service;

import com.evolvia.backend.adaptive.entity.ProviderCode;
import com.evolvia.backend.adaptive.entity.ProviderQuotaUsage;
import com.evolvia.backend.adaptive.entity.ProviderQuotaUsageId;
import com.evolvia.backend.adaptive.repository.ProviderQuotaUsageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Atomic PostgreSQL quota reservation and in-memory circuit breaker for external providers.
 */
@Service
@RequiredArgsConstructor
public class ProviderQuotaService {

    private static final int CIRCUIT_FAILURE_THRESHOLD = 3;
    private static final long CIRCUIT_OPEN_SECONDS = 900L; // 15 minutes

    private final ProviderQuotaUsageRepository quotaRepository;
    private final TransactionTemplate transactionTemplate;

    private final Map<ProviderCode, AtomicInteger> consecutiveFailures = new ConcurrentHashMap<>();
    private final Map<ProviderCode, Instant> circuitOpenUntil = new ConcurrentHashMap<>();

    public boolean isCircuitOpen(ProviderCode code) {
        Instant until = circuitOpenUntil.get(code);
        if (until == null) {
            return false;
        }
        if (Instant.now().isAfter(until)) {
            circuitOpenUntil.remove(code);
            consecutiveFailures.remove(code);
            return false;
        }
        return true;
    }

    public void recordSuccess(ProviderCode code) {
        consecutiveFailures.remove(code);
        circuitOpenUntil.remove(code);
    }

    public void recordFailure(ProviderCode code) {
        int count = consecutiveFailures.computeIfAbsent(code, k -> new AtomicInteger(0)).incrementAndGet();
        if (count >= CIRCUIT_FAILURE_THRESHOLD) {
            circuitOpenUntil.put(code, Instant.now().plusSeconds(CIRCUIT_OPEN_SECONDS));
        }
    }

    public synchronized boolean tryReserveQuota(ProviderCode code, int units, int dailyLimit) {
        if (isCircuitOpen(code)) {
            return false;
        }
        return Boolean.TRUE.equals(transactionTemplate.execute(status -> {
            LocalDate today = LocalDate.now(ZoneOffset.UTC);
            ProviderQuotaUsageId id = new ProviderQuotaUsageId(code, today);
            ProviderQuotaUsage usage = quotaRepository.findByIdForUpdate(id)
                    .orElseGet(() -> quotaRepository.saveAndFlush(ProviderQuotaUsage.builder()
                            .id(id)
                            .unitsUsed(0)
                            .dailyLimit(dailyLimit)
                            .build()));
            Instant now = Instant.now();
            if (!usage.canReserve(units, now)) {
                return false;
            }
            usage.reserve(units);
            quotaRepository.saveAndFlush(usage);
            return true;
        }));
    }

    @Transactional
    public void applyProviderBackoff(ProviderCode code, long backoffSeconds, int dailyLimit) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        ProviderQuotaUsageId id = new ProviderQuotaUsageId(code, today);
        ProviderQuotaUsage usage = quotaRepository.findByIdForUpdate(id)
                .orElseGet(() -> quotaRepository.saveAndFlush(ProviderQuotaUsage.builder()
                        .id(id)
                        .unitsUsed(0)
                        .dailyLimit(dailyLimit)
                        .build()));
        usage.applyBackoff(Instant.now().plusSeconds(Math.max(60L, backoffSeconds)));
        quotaRepository.save(usage);
        recordFailure(code);
    }
}
