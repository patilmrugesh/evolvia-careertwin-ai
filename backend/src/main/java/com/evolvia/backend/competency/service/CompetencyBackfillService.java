package com.evolvia.backend.competency.service;

import com.evolvia.backend.competency.config.CompetencyProperties;
import com.evolvia.backend.competency.repository.CompetencyProcessingLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Non-blocking, idempotent, bounded backfill for historical SUBMITTED assessment attempts
 * missing from {@code competency_processing_log} for the active algorithm version.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CompetencyBackfillService {

    private static final int USER_BATCH_SIZE = 25;

    private final CompetencyProcessingLogRepository processingLogRepository;
    private final CompetencyEvidenceService competencyEvidenceService;
    private final CompetencyProperties competencyProperties;

    @EventListener(ApplicationReadyEvent.class)
    public void backfillOnStartup() {
        if (!competencyProperties.isBackfillOnStartup()) {
            return;
        }
        CompletableFuture.runAsync(() -> {
            try {
                int rebuiltUsers = backfillMissingUsers();
                if (rebuiltUsers > 0) {
                    log.info("V1.3 competency backfill completed for {} user(s)", rebuiltUsers);
                }
            } catch (Exception ex) {
                log.warn("Non-fatal error during async V1.3 competency backfill: {}", ex.getMessage());
            }
        });
    }

    public int backfillMissingUsers() {
        String version = competencyProperties.getAlgorithmVersion();
        int processed = 0;
        while (true) {
            List<UUID> batch = processingLogRepository.findUserIdsWithUnprocessedSubmittedAttempts(
                    version, PageRequest.of(0, USER_BATCH_SIZE));
            if (batch.isEmpty()) {
                break;
            }
            for (UUID userId : batch) {
                competencyEvidenceService.rebuildForUser(userId);
                processed++;
            }
        }
        return processed;
    }
}
