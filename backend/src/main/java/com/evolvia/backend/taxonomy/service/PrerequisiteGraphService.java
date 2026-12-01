package com.evolvia.backend.taxonomy.service;

import com.evolvia.backend.taxonomy.entity.ConceptType;
import com.evolvia.backend.taxonomy.entity.PrerequisiteStrength;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * Deterministic DAG validation and topological ordering for the concept prerequisite graph.
 */
@Service
public class PrerequisiteGraphService {

    public record ConceptKey(ConceptType type, UUID id) {
    }

    public record DependencyEdge(ConceptKey target, ConceptKey prerequisite, PrerequisiteStrength strength) {
    }

    private enum VisitState {
        UNVISITED,
        VISITING,
        VISITED
    }

    /**
     * Validates that the prerequisite graph is a DAG (no directed cycles across any concept type).
     * Throws {@link IllegalStateException} if a cycle is detected.
     */
    public void validateAcyclic(Collection<ConceptKey> nodes, Collection<DependencyEdge> edges) {
        Map<ConceptKey, List<ConceptKey>> adjacency = new LinkedHashMap<>();
        for (ConceptKey node : nodes) {
            adjacency.computeIfAbsent(node, ignored -> new ArrayList<>());
        }
        for (DependencyEdge edge : edges) {
            adjacency.computeIfAbsent(edge.prerequisite(), ignored -> new ArrayList<>()).add(edge.target());
            adjacency.computeIfAbsent(edge.target(), ignored -> new ArrayList<>());
        }

        Map<ConceptKey, VisitState> state = new HashMap<>();
        for (ConceptKey node : adjacency.keySet()) {
            state.putIfAbsent(node, VisitState.UNVISITED);
        }

        for (ConceptKey node : adjacency.keySet()) {
            if (state.get(node) == VisitState.UNVISITED) {
                dfsCheckCycle(node, adjacency, state);
            }
        }
    }

    private void dfsCheckCycle(
            ConceptKey current,
            Map<ConceptKey, List<ConceptKey>> adjacency,
            Map<ConceptKey, VisitState> state) {
        state.put(current, VisitState.VISITING);
        for (ConceptKey neighbor : adjacency.getOrDefault(current, List.of())) {
            VisitState neighborState = state.getOrDefault(neighbor, VisitState.UNVISITED);
            if (neighborState == VisitState.VISITING) {
                throw new IllegalStateException(
                        "Cycle detected in prerequisite graph involving " + current + " -> " + neighbor);
            }
            if (neighborState == VisitState.UNVISITED) {
                dfsCheckCycle(neighbor, adjacency, state);
            }
        }
        state.put(current, VisitState.VISITED);
    }

    /**
     * Topologically orders items of a single {@link ConceptType} using Kahn's algorithm with a deterministic
     * tie-breaker. When {@code includeRecommended} is false, only {@link PrerequisiteStrength#REQUIRED} edges
     * constrain ordering; {@link PrerequisiteStrength#RECOMMENDED} edges remain advisory metadata.
     */
    public <T> List<T> topologicalSortSameType(
            List<T> items,
            Function<T, UUID> idExtractor,
            Comparator<T> tieBreaker,
            Collection<DependencyEdge> edges,
            ConceptType type,
            boolean includeRecommended) {
        if (items.size() <= 1) {
            return List.copyOf(items);
        }

        Map<UUID, T> itemById = new LinkedHashMap<>();
        for (T item : items) {
            itemById.put(idExtractor.apply(item), item);
        }

        Map<UUID, Set<UUID>> dependents = new HashMap<>();
        Map<UUID, Integer> inDegree = new HashMap<>();
        for (UUID id : itemById.keySet()) {
            dependents.put(id, new HashSet<>());
            inDegree.put(id, 0);
        }

        for (DependencyEdge edge : edges) {
            if (edge.target().type() != type || edge.prerequisite().type() != type) {
                continue;
            }
            if (!includeRecommended && edge.strength() != PrerequisiteStrength.REQUIRED) {
                continue;
            }
            UUID targetId = edge.target().id();
            UUID prereqId = edge.prerequisite().id();
            if (!itemById.containsKey(targetId) || !itemById.containsKey(prereqId) || targetId.equals(prereqId)) {
                continue;
            }
            if (dependents.get(prereqId).add(targetId)) {
                inDegree.merge(targetId, 1, Integer::sum);
            }
        }

        PriorityQueue<T> ready = new PriorityQueue<>(tieBreaker);
        for (Map.Entry<UUID, T> entry : itemById.entrySet()) {
            if (inDegree.get(entry.getKey()) == 0) {
                ready.add(entry.getValue());
            }
        }

        List<T> ordered = new ArrayList<>(items.size());
        while (!ready.isEmpty()) {
            T current = ready.poll();
            ordered.add(current);
            UUID currentId = idExtractor.apply(current);
            for (UUID dependentId : dependents.getOrDefault(currentId, Set.of())) {
                int remaining = inDegree.get(dependentId) - 1;
                inDegree.put(dependentId, remaining);
                if (remaining == 0) {
                    ready.add(itemById.get(dependentId));
                }
            }
        }

        if (ordered.size() != items.size()) {
            throw new IllegalStateException("Cycle detected while topologically sorting " + type + " nodes");
        }

        return List.copyOf(ordered);
    }
}
