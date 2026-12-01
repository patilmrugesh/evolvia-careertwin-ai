package com.evolvia.backend.taxonomy.service;

import com.evolvia.backend.taxonomy.entity.ConceptType;
import com.evolvia.backend.taxonomy.entity.PrerequisiteStrength;
import com.evolvia.backend.taxonomy.service.PrerequisiteGraphService.ConceptKey;
import com.evolvia.backend.taxonomy.service.PrerequisiteGraphService.DependencyEdge;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PrerequisiteGraphServiceTest {

    private final PrerequisiteGraphService graphService = new PrerequisiteGraphService();

    private record Node(UUID id, int order) {
    }

    @Test
    void validateAcyclic_acceptsValidDag() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();

        List<ConceptKey> nodes = List.of(
                new ConceptKey(ConceptType.TOPIC, a),
                new ConceptKey(ConceptType.TOPIC, b),
                new ConceptKey(ConceptType.TOPIC, c)
        );
        List<DependencyEdge> edges = List.of(
                new DependencyEdge(new ConceptKey(ConceptType.TOPIC, b), new ConceptKey(ConceptType.TOPIC, a), PrerequisiteStrength.REQUIRED),
                new DependencyEdge(new ConceptKey(ConceptType.TOPIC, c), new ConceptKey(ConceptType.TOPIC, b), PrerequisiteStrength.RECOMMENDED)
        );

        graphService.validateAcyclic(nodes, edges);
    }

    @Test
    void validateAcyclic_throwsOnTransitiveCycle() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();

        ConceptKey keyA = new ConceptKey(ConceptType.TOPIC, a);
        ConceptKey keyB = new ConceptKey(ConceptType.TOPIC, b);
        ConceptKey keyC = new ConceptKey(ConceptType.TOPIC, c);

        List<DependencyEdge> edges = List.of(
                new DependencyEdge(keyB, keyA, PrerequisiteStrength.REQUIRED),
                new DependencyEdge(keyC, keyB, PrerequisiteStrength.REQUIRED),
                new DependencyEdge(keyA, keyC, PrerequisiteStrength.REQUIRED)
        );

        assertThatThrownBy(() -> graphService.validateAcyclic(List.of(keyA, keyB, keyC), edges))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cycle detected");
    }

    @Test
    void topologicalSortSameType_respectsRequiredEdgesAndDisplayOrderTieBreaker() {
        Node n1 = new Node(UUID.fromString("00000000-0000-0000-0000-000000000001"), 1);
        Node n2 = new Node(UUID.fromString("00000000-0000-0000-0000-000000000002"), 2);
        Node n3 = new Node(UUID.fromString("00000000-0000-0000-0000-000000000003"), 3);

        // n1 (order 1) requires n3 (order 3), so n3 must come before n1; n2 (order 2) is independent.
        List<DependencyEdge> edges = List.of(
                new DependencyEdge(
                        new ConceptKey(ConceptType.TOPIC, n1.id()),
                        new ConceptKey(ConceptType.TOPIC, n3.id()),
                        PrerequisiteStrength.REQUIRED
                )
        );

        List<Node> sorted = graphService.topologicalSortSameType(
                List.of(n1, n2, n3),
                Node::id,
                Comparator.comparingInt(Node::order),
                edges,
                ConceptType.TOPIC,
                false
        );

        assertThat(sorted).containsExactly(n2, n3, n1);
    }

    @Test
    void topologicalSortSameType_distinguishesRequiredFromRecommended() {
        Node n1 = new Node(UUID.fromString("00000000-0000-0000-0000-000000000001"), 1);
        Node n2 = new Node(UUID.fromString("00000000-0000-0000-0000-000000000002"), 2);

        // n1 has a RECOMMENDED prerequisite on n2, not REQUIRED.
        List<DependencyEdge> edges = List.of(
                new DependencyEdge(
                        new ConceptKey(ConceptType.TOPIC, n1.id()),
                        new ConceptKey(ConceptType.TOPIC, n2.id()),
                        PrerequisiteStrength.RECOMMENDED
                )
        );

        List<Node> requiredOnly = graphService.topologicalSortSameType(
                List.of(n1, n2),
                Node::id,
                Comparator.comparingInt(Node::order),
                edges,
                ConceptType.TOPIC,
                false
        );
        assertThat(requiredOnly).containsExactly(n1, n2);

        List<Node> withRecommended = graphService.topologicalSortSameType(
                List.of(n1, n2),
                Node::id,
                Comparator.comparingInt(Node::order),
                edges,
                ConceptType.TOPIC,
                true
        );
        assertThat(withRecommended).containsExactly(n2, n1);
    }

    @Test
    void topologicalSortSameType_throwsOnCycle() {
        Node n1 = new Node(UUID.randomUUID(), 1);
        Node n2 = new Node(UUID.randomUUID(), 2);

        List<DependencyEdge> edges = List.of(
                new DependencyEdge(new ConceptKey(ConceptType.TOPIC, n1.id()), new ConceptKey(ConceptType.TOPIC, n2.id()), PrerequisiteStrength.REQUIRED),
                new DependencyEdge(new ConceptKey(ConceptType.TOPIC, n2.id()), new ConceptKey(ConceptType.TOPIC, n1.id()), PrerequisiteStrength.REQUIRED)
        );

        assertThatThrownBy(() -> graphService.topologicalSortSameType(
                List.of(n1, n2),
                Node::id,
                Comparator.comparingInt(Node::order),
                edges,
                ConceptType.TOPIC,
                false
        )).isInstanceOf(IllegalStateException.class);
    }
}
