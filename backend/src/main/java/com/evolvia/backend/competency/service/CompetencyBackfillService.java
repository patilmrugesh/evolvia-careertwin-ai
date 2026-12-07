package com.evolvia.backend.competency.service;

import com.evolvia.backend.competency.config.CompetencyProperties;
import com.evolvia.backend.competency.repository.CompetencyProcessingLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Idempotent, bounded startup backfill for historical SUBMITTED assessment attempts
 * created prior to V1.3 deployment.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CompetencyBackfillService {

    private static final int BATCH_SIZE = 100;

    private final CompetencyProcessingLogRepository processingLogRepository;
    private final CompetencyEvidenceService competencyEvidenceService;
    private final CompetencyProperties competencyProperties;

    @EventListener(ApplicationReadyEvent.class)
    public void backfillOnStartup() {
        if (!competencyProperties.isBackfillOnStartup()) {
            return;
        }
        int rebuiltUsers = backfillMissingUsers();
        if (rebuiltUsers > 0) {
            log.info("V1.3 competency backfill completed for {} user(s)", rebuiltUsers);
        }
    }

    public int backfillMissingUsers() {
        List<UUID> userIds = processingLogRepository.findUserIdsWithUnprocessedSubmittedAttempts();
        if (userIds.isEmpty()) {
            return 0;
        }
        int processed = 0;
        for (int i = 0; i < userIds.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, userIds.size());
            for (UUID userId : userIds.subList(i, end)) {
                competencyEvidenceService.rebuildForUser(userId);
                processed++;
            }
        }
        return processed;
    }
}
