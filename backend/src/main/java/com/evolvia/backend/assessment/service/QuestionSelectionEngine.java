package com.evolvia.backend.assessment.service;

import com.evolvia.backend.assessment.entity.Difficulty;
import com.evolvia.backend.assessment.entity.Question;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Deterministic, domain-independent question selection engine.
 *
 * <p>Guarantees:
 * <ul>
 *   <li>At most one question per {@code questionGroupId} in any single attempt.</li>
 *   <li>Prefers unseen question groups first, followed by least recently exposed groups.</li>
 *   <li>Balances topic coverage via round-robin across topics while honoring difficulty targets.</li>
 *   <li>Never fabricates questions when fewer published items exist than requested.</li>
 * </ul>
 */
@Service
public class QuestionSelectionEngine {

    public record SelectionResult(
            List<Question> selectedQuestions,
            int availableCount,
            String coverageNotice
    ) {
    }

    public SelectionResult select(
            List<Question> candidates,
            Map<UUID, Instant> lastExposedByGroupId,
            Integer requestedCount) {
        if (candidates.isEmpty()) {
            return new SelectionResult(List.of(), 0, "No published questions are available for this scope.");
        }

        // 1. Deduplicate by questionGroupId (deterministic tie-break by highest version, then id)
        Map<UUID, Question> byGroup = new LinkedHashMap<>();
        List<Question> sortedCandidates = candidates.stream()
                .sorted(Comparator.comparing((Question q) -> q.getSkill().getId())
                        .thenComparing(q -> q.getTopic() != null ? q.getTopic().getId() : new UUID(0L, 0L))
                        .thenComparing(Question::getVersion, Comparator.reverseOrder())
                        .thenComparing(Question::getId))
                .toList();

        for (Question q : sortedCandidates) {
            UUID groupId = q.getQuestionGroupId() != null ? q.getQuestionGroupId() : q.getId();
            byGroup.putIfAbsent(groupId, q);
        }

        List<Question> uniquePool = new ArrayList<>(byGroup.values());
        int available = uniquePool.size();

        if (requestedCount == null || requestedCount >= available) {
            String notice = (requestedCount != null && requestedCount > available)
                    ? "Only " + available + " published question(s) are available for this scope (requested " + requestedCount + ")."
                    : null;
            return new SelectionResult(List.copyOf(uniquePool), available, notice);
        }

        // 2. Group pool by topic (null topic falls into sentinel UUID) and sort each bucket by exposure then difficulty/id
        UUID noTopicSentinel = new UUID(0L, 0L);
        Map<UUID, List<Question>> topicBuckets = new LinkedHashMap<>();
        Comparator<Question> exposureComparator = Comparator
                .comparing((Question q) -> lastExposedByGroupId.get(q.getQuestionGroupId() != null ? q.getQuestionGroupId() : q.getId()),
                        Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(Question::getId);

        for (Question q : uniquePool) {
            UUID topicKey = q.getTopic() != null ? q.getTopic().getId() : noTopicSentinel;
            topicBuckets.computeIfAbsent(topicKey, ignored -> new ArrayList<>()).add(q);
        }
        topicBuckets.values().forEach(bucket -> bucket.sort(exposureComparator));

        // 3. Target difficulty quotas (30% EASY, 45% MEDIUM, 25% HARD)
        Map<Difficulty, Integer> difficultyRemaining = computeDifficultyTargets(requestedCount);

        List<Question> selected = new ArrayList<>(requestedCount);
        Set<UUID> selectedIds = new HashSet<>();
        List<UUID> topicKeys = new ArrayList<>(topicBuckets.keySet());
        topicKeys.sort(Comparator.naturalOrder());

        // 4. Round-robin across topics while matching remaining difficulty quotas & exposure priority
        boolean progress = true;
        while (selected.size() < requestedCount && progress) {
            progress = false;
            for (UUID topicKey : topicKeys) {
                if (selected.size() >= requestedCount) {
                    break;
                }
                List<Question> bucket = topicBuckets.get(topicKey);
                Question pick = pickBestCandidate(bucket, selectedIds, difficultyRemaining, lastExposedByGroupId);
                if (pick != null) {
                    selected.add(pick);
                    selectedIds.add(pick.getId());
                    difficultyRemaining.computeIfPresent(pick.getDifficulty(), (k, v) -> Math.max(0, v - 1));
                    progress = true;
                }
            }
        }

        // Keep final order deterministic by skill -> topic -> id
        selected.sort(Comparator.comparing((Question q) -> q.getSkill().getId())
                .thenComparing(q -> q.getTopic() != null ? q.getTopic().getId() : noTopicSentinel)
                .thenComparing(Question::getId));

        return new SelectionResult(List.copyOf(selected), available, null);
    }

    private Question pickBestCandidate(
            List<Question> bucket,
            Set<UUID> selectedIds,
            Map<Difficulty, Integer> difficultyRemaining,
            Map<UUID, Instant> lastExposedByGroupId) {
        // First pass: unseen item whose difficulty still has remaining quota
        for (Question q : bucket) {
            UUID gid = q.getQuestionGroupId() != null ? q.getQuestionGroupId() : q.getId();
            if (!selectedIds.contains(q.getId())
                    && lastExposedByGroupId.get(gid) == null
                    && difficultyRemaining.getOrDefault(q.getDifficulty(), 0) > 0) {
                return q;
            }
        }
        // Second pass: any remaining item in exposure order (unseen first, then least recently exposed)
        for (Question q : bucket) {
            if (!selectedIds.contains(q.getId())) {
                return q;
            }
        }
        return null;
    }

    private Map<Difficulty, Integer> computeDifficultyTargets(int count) {
        int easy = (int) Math.round(count * 0.30);
        int hard = (int) Math.round(count * 0.25);
        int medium = Math.max(0, count - easy - hard);
        Map<Difficulty, Integer> targets = new EnumMap<>(Difficulty.class);
        targets.put(Difficulty.EASY, easy);
        targets.put(Difficulty.MEDIUM, medium);
        targets.put(Difficulty.HARD, hard);
        return targets;
    }
}
