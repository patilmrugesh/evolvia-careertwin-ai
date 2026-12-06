package com.evolvia.backend.taxonomy.service;

import com.evolvia.backend.assessment.dto.ResolvedSkillCompetency;
import com.evolvia.backend.assessment.entity.StudentSubtopicScore;
import com.evolvia.backend.assessment.entity.StudentTopicScore;
import com.evolvia.backend.assessment.repository.QuestionRepository;
import com.evolvia.backend.assessment.repository.StudentSubtopicScoreRepository;
import com.evolvia.backend.assessment.repository.StudentTopicScoreRepository;
import com.evolvia.backend.assessment.service.CompetencyResolutionService;
import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.career.entity.RoleSkill;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.CareerRoleRepository;
import com.evolvia.backend.career.repository.RoleSkillRepository;
import com.evolvia.backend.career.repository.SkillRepository;
import com.evolvia.backend.common.exception.ResourceNotFoundException;
import com.evolvia.backend.roadmap.entity.LearningResource;
import com.evolvia.backend.roadmap.repository.LearningResourceRepository;
import com.evolvia.backend.taxonomy.dto.CareerTaxonomyResponse;
import com.evolvia.backend.taxonomy.dto.CareerTaxonomySkillResponse;
import com.evolvia.backend.taxonomy.dto.PrerequisiteNodeResponse;
import com.evolvia.backend.taxonomy.dto.SkillSummaryResponse;
import com.evolvia.backend.taxonomy.dto.SkillTaxonomyResponse;
import com.evolvia.backend.taxonomy.dto.SubtopicDetailResponse;
import com.evolvia.backend.taxonomy.dto.SubtopicSummaryResponse;
import com.evolvia.backend.taxonomy.dto.TaxonomyLearningResourceResponse;
import com.evolvia.backend.taxonomy.dto.TopicDetailResponse;
import com.evolvia.backend.taxonomy.dto.TopicSummaryResponse;
import com.evolvia.backend.taxonomy.entity.ConceptPrerequisite;
import com.evolvia.backend.taxonomy.entity.ConceptType;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.taxonomy.repository.ConceptPrerequisiteRepository;
import com.evolvia.backend.taxonomy.repository.SkillSubtopicRepository;
import com.evolvia.backend.taxonomy.repository.SkillTopicRepository;
import com.evolvia.backend.taxonomy.service.PrerequisiteGraphService.ConceptKey;
import com.evolvia.backend.taxonomy.service.PrerequisiteGraphService.DependencyEdge;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Read-only service for exploring the Evolvia Skill -> Topic -> Subtopic taxonomy
 * and prerequisite DAG without altering V1.0 scoring or roadmap contracts.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TaxonomyService {

    private static final String UNKNOWN_STATUS = "UNKNOWN";

    private final SkillRepository skillRepository;
    private final CareerRoleRepository careerRoleRepository;
    private final RoleSkillRepository roleSkillRepository;
    private final SkillTopicRepository skillTopicRepository;
    private final SkillSubtopicRepository skillSubtopicRepository;
    private final ConceptPrerequisiteRepository conceptPrerequisiteRepository;
    private final LearningResourceRepository learningResourceRepository;
    private final QuestionRepository questionRepository;
    private final StudentTopicScoreRepository studentTopicScoreRepository;
    private final StudentSubtopicScoreRepository studentSubtopicScoreRepository;
    private final CompetencyResolutionService competencyResolutionService;
    private final PrerequisiteGraphService prerequisiteGraphService;

    public List<SkillSummaryResponse> listSkills(UUID userId) {
        List<Skill> skills = skillRepository.findAllByOrderByNameAsc();
        List<SkillTopic> allTopics = skillTopicRepository.findByActiveTrueOrderBySkillIdAscDisplayOrderAsc();
        List<SkillSubtopic> allSubtopics = skillSubtopicRepository.findByActiveTrueOrderByTopicIdAscDisplayOrderAsc();
        List<ConceptPrerequisite> allPrereqs = conceptPrerequisiteRepository.findAllWithConcepts();
        List<LearningResource> allResources = learningResourceRepository.findAllActiveWithTaxonomy();
        QuestionCounts questionCounts = loadQuestionCounts();
        Map<UUID, ResolvedSkillCompetency> competencyBySkill =
                competencyResolutionService.resolveLatestBySkill(userId);

        Map<UUID, Integer> topicCountBySkill = new HashMap<>();
        for (SkillTopic topic : allTopics) {
            topicCountBySkill.merge(topic.getSkill().getId(), 1, Integer::sum);
        }
        Map<UUID, Integer> subtopicCountBySkill = new HashMap<>();
        for (SkillSubtopic subtopic : allSubtopics) {
            subtopicCountBySkill.merge(subtopic.getSkill().getId(), 1, Integer::sum);
        }
        Map<UUID, Integer> resourceCountBySkill = new HashMap<>();
        for (LearningResource lr : allResources) {
            resourceCountBySkill.merge(lr.getSkill().getId(), 1, Integer::sum);
        }
        Map<ConceptKey, List<PrerequisiteNodeResponse>> prereqsByTarget = indexPrerequisitesByTarget(allPrereqs);

        return skills.stream().map(skill -> {
            ResolvedSkillCompetency competency = competencyBySkill.get(skill.getId());
            String evidenceStatus = competency != null ? competency.status().name() : UNKNOWN_STATUS;
            BigDecimal score = competency != null ? competency.score() : null;
            return new SkillSummaryResponse(
                    skill.getId(),
                    skill.getName(),
                    skill.getCategory(),
                    topicCountBySkill.getOrDefault(skill.getId(), 0),
                    subtopicCountBySkill.getOrDefault(skill.getId(), 0),
                    questionCounts.skillCounts().getOrDefault(skill.getId(), 0L),
                    resourceCountBySkill.getOrDefault(skill.getId(), 0),
                    evidenceStatus,
                    score,
                    prereqsByTarget.getOrDefault(new ConceptKey(ConceptType.SKILL, skill.getId()), List.of())
            );
        }).toList();
    }

    public SkillTaxonomyResponse getSkillTaxonomy(UUID userId, UUID skillId) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("SKILL_NOT_FOUND", "Skill not found"));

        List<SkillTopic> topics = skillTopicRepository.findBySkillIdAndActiveTrueOrderByDisplayOrderAsc(skillId);
        List<SkillSubtopic> subtopics = skillSubtopicRepository.findBySkillIdAndActiveTrueOrderByTopicIdAscDisplayOrderAsc(skillId);
        List<ConceptPrerequisite> allPrereqs = conceptPrerequisiteRepository.findAllWithConcepts();
        List<LearningResource> resources = learningResourceRepository.findActiveWithTaxonomyBySkillIds(List.of(skillId));
        QuestionCounts questionCounts = loadQuestionCounts();
        Map<UUID, ResolvedSkillCompetency> competencyBySkill =
                competencyResolutionService.resolveLatestBySkill(userId);

        ResolvedSkillCompetency competency = competencyBySkill.get(skillId);
        String evidenceStatus = competency != null ? competency.status().name() : UNKNOWN_STATUS;
        BigDecimal score = competency != null ? competency.score() : null;

        Map<ConceptKey, List<PrerequisiteNodeResponse>> prereqsByTarget = indexPrerequisitesByTarget(allPrereqs);
        List<DependencyEdge> edges = toDependencyEdges(allPrereqs);

        List<SkillTopic> orderedTopics = prerequisiteGraphService.topologicalSortSameType(
                topics,
                SkillTopic::getId,
                Comparator.comparingInt(SkillTopic::getDisplayOrder).thenComparing(SkillTopic::getId),
                edges,
                ConceptType.TOPIC,
                false
        );

        Map<UUID, List<SkillSubtopic>> subtopicsByTopic = new HashMap<>();
        for (SkillSubtopic subtopic : subtopics) {
            subtopicsByTopic.computeIfAbsent(subtopic.getTopic().getId(), ignored -> new ArrayList<>()).add(subtopic);
        }

        Map<UUID, List<TaxonomyLearningResourceResponse>> resourcesByTopic = new HashMap<>();
        List<TaxonomyLearningResourceResponse> skillLevelResources = new ArrayList<>();
        for (LearningResource lr : resources) {
            TaxonomyLearningResourceResponse dto = toResourceDto(lr);
            if (lr.getTopic() == null) {
                skillLevelResources.add(dto);
            } else {
                resourcesByTopic.computeIfAbsent(lr.getTopic().getId(), ignored -> new ArrayList<>()).add(dto);
            }
        }

        Map<UUID, String> topicMasteryById = new HashMap<>();
        for (StudentTopicScore ts : studentTopicScoreRepository.findSubmittedTopicScoresForSkillOrderByLatest(userId, skillId)) {
            topicMasteryById.putIfAbsent(ts.getTopic().getId(), ts.getEvidenceStatus().name());
        }
        Map<UUID, String> subtopicMasteryById = new HashMap<>();
        for (StudentSubtopicScore sts : studentSubtopicScoreRepository.findSubmittedSubtopicScoresForSkillOrderByLatest(userId, skillId)) {
            subtopicMasteryById.putIfAbsent(sts.getSubtopic().getId(), sts.getEvidenceStatus().name());
        }

        List<TopicSummaryResponse> topicResponses = orderedTopics.stream()
                .map(topic -> toTopicSummary(
                        topic,
                        subtopicsByTopic.getOrDefault(topic.getId(), List.of()),
                        resourcesByTopic.getOrDefault(topic.getId(), List.of()),
                        prereqsByTarget,
                        edges,
                        questionCounts,
                        topicMasteryById,
                        subtopicMasteryById
                ))
                .toList();

        return new SkillTaxonomyResponse(
                skill.getId(),
                skill.getName(),
                skill.getCategory(),
                evidenceStatus,
                score,
                questionCounts.skillCounts().getOrDefault(skillId, 0L),
                prereqsByTarget.getOrDefault(new ConceptKey(ConceptType.SKILL, skillId), List.of()),
                topicResponses,
                List.copyOf(skillLevelResources)
        );
    }

    public TopicDetailResponse getTopicDetail(UUID topicId) {
        SkillTopic topic = skillTopicRepository.findWithSkillByIdAndActiveTrue(topicId)
                .orElseThrow(() -> new ResourceNotFoundException("TOPIC_NOT_FOUND", "Topic not found"));

        List<SkillSubtopic> subtopics = skillSubtopicRepository.findByTopicIdAndActiveTrueOrderByDisplayOrderAsc(topicId);
        List<ConceptPrerequisite> allPrereqs = conceptPrerequisiteRepository.findAllWithConcepts();
        List<LearningResource> skillResources = learningResourceRepository.findActiveWithTaxonomyBySkillIds(
                List.of(topic.getSkill().getId()));
        QuestionCounts questionCounts = loadQuestionCounts();

        Map<ConceptKey, List<PrerequisiteNodeResponse>> prereqsByTarget = indexPrerequisitesByTarget(allPrereqs);
        Map<ConceptKey, List<PrerequisiteNodeResponse>> unlocksBySource = indexUnlocksBySource(allPrereqs);
        List<DependencyEdge> edges = toDependencyEdges(allPrereqs);

        List<SkillSubtopic> orderedSubtopics = prerequisiteGraphService.topologicalSortSameType(
                subtopics,
                SkillSubtopic::getId,
                Comparator.comparingInt(SkillSubtopic::getDisplayOrder).thenComparing(SkillSubtopic::getId),
                edges,
                ConceptType.SUBTOPIC,
                false
        );

        List<SubtopicSummaryResponse> subtopicDtos = orderedSubtopics.stream()
                .map(st -> toSubtopicSummary(st, prereqsByTarget, questionCounts))
                .toList();

        List<TaxonomyLearningResourceResponse> topicResources = skillResources.stream()
                .filter(lr -> lr.getTopic() != null && lr.getTopic().getId().equals(topicId))
                .map(this::toResourceDto)
                .toList();

        ConceptKey topicKey = new ConceptKey(ConceptType.TOPIC, topicId);
        return new TopicDetailResponse(
                topic.getId(),
                topic.getSkill().getId(),
                topic.getSkill().getName(),
                topic.getSlug(),
                topic.getName(),
                topic.getDescription(),
                topic.getLearningObjective(),
                topic.getDifficulty().name(),
                topic.getDisplayOrder(),
                questionCounts.topicCounts().getOrDefault(topicId, 0L),
                UNKNOWN_STATUS,
                prereqsByTarget.getOrDefault(topicKey, List.of()),
                unlocksBySource.getOrDefault(topicKey, List.of()),
                subtopicDtos,
                topicResources
        );
    }

    public SubtopicDetailResponse getSubtopicDetail(UUID subtopicId) {
        SkillSubtopic subtopic = skillSubtopicRepository.findWithSkillAndTopicByIdAndActiveTrue(subtopicId)
                .orElseThrow(() -> new ResourceNotFoundException("SUBTOPIC_NOT_FOUND", "Subtopic not found"));

        List<ConceptPrerequisite> allPrereqs = conceptPrerequisiteRepository.findAllWithConcepts();
        List<LearningResource> skillResources = learningResourceRepository.findActiveWithTaxonomyBySkillIds(
                List.of(subtopic.getSkill().getId()));
        QuestionCounts questionCounts = loadQuestionCounts();

        Map<ConceptKey, List<PrerequisiteNodeResponse>> prereqsByTarget = indexPrerequisitesByTarget(allPrereqs);
        Map<ConceptKey, List<PrerequisiteNodeResponse>> unlocksBySource = indexUnlocksBySource(allPrereqs);

        List<TaxonomyLearningResourceResponse> resources = skillResources.stream()
                .filter(lr -> (lr.getSubtopic() != null && lr.getSubtopic().getId().equals(subtopicId))
                        || (lr.getSubtopic() == null && lr.getTopic() != null
                        && lr.getTopic().getId().equals(subtopic.getTopic().getId())))
                .map(this::toResourceDto)
                .toList();

        ConceptKey subtopicKey = new ConceptKey(ConceptType.SUBTOPIC, subtopicId);
        return new SubtopicDetailResponse(
                subtopic.getId(),
                subtopic.getSkill().getId(),
                subtopic.getSkill().getName(),
                subtopic.getTopic().getId(),
                subtopic.getTopic().getName(),
                subtopic.getSlug(),
                subtopic.getName(),
                subtopic.getDescription(),
                subtopic.getLearningObjective(),
                subtopic.getDifficulty().name(),
                subtopic.getDisplayOrder(),
                questionCounts.subtopicCounts().getOrDefault(subtopicId, 0L),
                UNKNOWN_STATUS,
                prereqsByTarget.getOrDefault(subtopicKey, List.of()),
                unlocksBySource.getOrDefault(subtopicKey, List.of()),
                resources
        );
    }

    public CareerTaxonomyResponse getCareerTaxonomy(UUID userId, UUID roleId) {
        CareerRole role = careerRoleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("CAREER_ROLE_NOT_FOUND", "Career role not found"));

        List<RoleSkill> roleSkills = roleSkillRepository.findByIdRoleIdOrderByWeightDescSkillIdAsc(roleId);
        List<UUID> skillIds = roleSkills.stream().map(rs -> rs.getSkill().getId()).toList();
        List<SkillTopic> topics = skillIds.isEmpty() ? List.of()
                : skillTopicRepository.findBySkillIdInAndActiveTrueOrderBySkillIdAscDisplayOrderAsc(skillIds);
        List<SkillSubtopic> subtopics = skillIds.isEmpty() ? List.of()
                : skillSubtopicRepository.findBySkillIdInAndActiveTrueOrderByTopicIdAscDisplayOrderAsc(skillIds);
        List<LearningResource> resources = skillIds.isEmpty() ? List.of()
                : learningResourceRepository.findActiveWithTaxonomyBySkillIds(skillIds);
        List<ConceptPrerequisite> allPrereqs = conceptPrerequisiteRepository.findAllWithConcepts();
        QuestionCounts questionCounts = loadQuestionCounts();
        Map<UUID, ResolvedSkillCompetency> competencyBySkill =
                competencyResolutionService.resolveLatestBySkill(userId);

        Map<ConceptKey, List<PrerequisiteNodeResponse>> prereqsByTarget = indexPrerequisitesByTarget(allPrereqs);
        List<DependencyEdge> edges = toDependencyEdges(allPrereqs);

        List<RoleSkill> orderedRoleSkills = prerequisiteGraphService.topologicalSortSameType(
                roleSkills,
                rs -> rs.getSkill().getId(),
                Comparator.comparing(RoleSkill::getWeight, Comparator.reverseOrder())
                        .thenComparing(rs -> rs.getSkill().getName()),
                edges,
                ConceptType.SKILL,
                false
        );

        Map<UUID, List<SkillTopic>> topicsBySkill = new HashMap<>();
        for (SkillTopic topic : topics) {
            topicsBySkill.computeIfAbsent(topic.getSkill().getId(), ignored -> new ArrayList<>()).add(topic);
        }
        Map<UUID, List<SkillSubtopic>> subtopicsByTopic = new HashMap<>();
        for (SkillSubtopic subtopic : subtopics) {
            subtopicsByTopic.computeIfAbsent(subtopic.getTopic().getId(), ignored -> new ArrayList<>()).add(subtopic);
        }
        Map<UUID, List<TaxonomyLearningResourceResponse>> resourcesByTopic = new HashMap<>();
        for (LearningResource lr : resources) {
            if (lr.getTopic() != null) {
                resourcesByTopic.computeIfAbsent(lr.getTopic().getId(), ignored -> new ArrayList<>())
                        .add(toResourceDto(lr));
            }
        }

        List<CareerTaxonomySkillResponse> skillResponses = orderedRoleSkills.stream().map(rs -> {
            Skill skill = rs.getSkill();
            UUID skillId = skill.getId();
            ResolvedSkillCompetency competency = competencyBySkill.get(skillId);
            String evidenceStatus = competency != null ? competency.status().name() : UNKNOWN_STATUS;
            BigDecimal score = competency != null ? competency.score() : null;

            List<SkillTopic> orderedTopics = prerequisiteGraphService.topologicalSortSameType(
                    topicsBySkill.getOrDefault(skillId, List.of()),
                    SkillTopic::getId,
                    Comparator.comparingInt(SkillTopic::getDisplayOrder).thenComparing(SkillTopic::getId),
                    edges,
                    ConceptType.TOPIC,
                    false
            );

            List<TopicSummaryResponse> topicDtos = orderedTopics.stream()
                    .map(t -> toTopicSummary(
                            t,
                            subtopicsByTopic.getOrDefault(t.getId(), List.of()),
                            resourcesByTopic.getOrDefault(t.getId(), List.of()),
                            prereqsByTarget,
                            edges,
                            questionCounts
                    ))
                    .toList();

            return new CareerTaxonomySkillResponse(
                    skillId,
                    skill.getName(),
                    skill.getCategory(),
                    rs.getWeight(),
                    rs.getRequiredLevel(),
                    evidenceStatus,
                    score,
                    prereqsByTarget.getOrDefault(new ConceptKey(ConceptType.SKILL, skillId), List.of()),
                    topicDtos
            );
        }).toList();

        return new CareerTaxonomyResponse(role.getId(), role.getName(), role.getDescription(), skillResponses);
    }

    private TopicSummaryResponse toTopicSummary(
            SkillTopic topic,
            List<SkillSubtopic> subtopics,
            List<TaxonomyLearningResourceResponse> resources,
            Map<ConceptKey, List<PrerequisiteNodeResponse>> prereqsByTarget,
            List<DependencyEdge> edges,
            QuestionCounts questionCounts) {
        return toTopicSummary(topic, subtopics, resources, prereqsByTarget, edges, questionCounts, Map.of(), Map.of());
    }

    private TopicSummaryResponse toTopicSummary(
            SkillTopic topic,
            List<SkillSubtopic> subtopics,
            List<TaxonomyLearningResourceResponse> resources,
            Map<ConceptKey, List<PrerequisiteNodeResponse>> prereqsByTarget,
            List<DependencyEdge> edges,
            QuestionCounts questionCounts,
            Map<UUID, String> topicMasteryById,
            Map<UUID, String> subtopicMasteryById) {
        List<SkillSubtopic> orderedSubtopics = prerequisiteGraphService.topologicalSortSameType(
                subtopics,
                SkillSubtopic::getId,
                Comparator.comparingInt(SkillSubtopic::getDisplayOrder).thenComparing(SkillSubtopic::getId),
                edges,
                ConceptType.SUBTOPIC,
                false
        );

        List<SubtopicSummaryResponse> subtopicDtos = orderedSubtopics.stream()
                .map(st -> toSubtopicSummary(st, prereqsByTarget, questionCounts, subtopicMasteryById))
                .toList();

        return new TopicSummaryResponse(
                topic.getId(),
                topic.getSkill().getId(),
                topic.getSlug(),
                topic.getName(),
                topic.getDescription(),
                topic.getLearningObjective(),
                topic.getDifficulty().name(),
                topic.getDisplayOrder(),
                questionCounts.topicCounts().getOrDefault(topic.getId(), 0L),
                topicMasteryById.getOrDefault(topic.getId(), UNKNOWN_STATUS),
                prereqsByTarget.getOrDefault(new ConceptKey(ConceptType.TOPIC, topic.getId()), List.of()),
                subtopicDtos,
                List.copyOf(resources)
        );
    }

    private SubtopicSummaryResponse toSubtopicSummary(
            SkillSubtopic subtopic,
            Map<ConceptKey, List<PrerequisiteNodeResponse>> prereqsByTarget,
            QuestionCounts questionCounts) {
        return toSubtopicSummary(subtopic, prereqsByTarget, questionCounts, Map.of());
    }

    private SubtopicSummaryResponse toSubtopicSummary(
            SkillSubtopic subtopic,
            Map<ConceptKey, List<PrerequisiteNodeResponse>> prereqsByTarget,
            QuestionCounts questionCounts,
            Map<UUID, String> subtopicMasteryById) {
        return new SubtopicSummaryResponse(
                subtopic.getId(),
                subtopic.getSkill().getId(),
                subtopic.getTopic().getId(),
                subtopic.getSlug(),
                subtopic.getName(),
                subtopic.getDescription(),
                subtopic.getLearningObjective(),
                subtopic.getDifficulty().name(),
                subtopic.getDisplayOrder(),
                questionCounts.subtopicCounts().getOrDefault(subtopic.getId(), 0L),
                subtopicMasteryById.getOrDefault(subtopic.getId(), UNKNOWN_STATUS),
                prereqsByTarget.getOrDefault(new ConceptKey(ConceptType.SUBTOPIC, subtopic.getId()), List.of())
        );
    }

    private TaxonomyLearningResourceResponse toResourceDto(LearningResource lr) {
        return new TaxonomyLearningResourceResponse(
                lr.getId(),
                lr.getTitle(),
                lr.getProvider(),
                lr.getResourceType().name(),
                lr.getUrl(),
                lr.getDifficulty().name(),
                lr.getEstimatedMinutes() != null ? lr.getEstimatedMinutes() : 0,
                lr.getLearningObjective(),
                lr.getTopic() != null ? lr.getTopic().getId() : null,
                lr.getSubtopic() != null ? lr.getSubtopic().getId() : null
        );
    }

    private Map<ConceptKey, List<PrerequisiteNodeResponse>> indexPrerequisitesByTarget(
            List<ConceptPrerequisite> allPrereqs) {
        Map<ConceptKey, List<PrerequisiteNodeResponse>> result = new HashMap<>();
        for (ConceptPrerequisite cp : allPrereqs) {
            if (!isEdgeActive(cp)) {
                continue;
            }
            UUID targetId = cp.resolveTargetId();
            UUID prereqId = cp.resolvePrerequisiteId();
            if (targetId == null || prereqId == null) {
                continue;
            }
            ConceptKey targetKey = new ConceptKey(cp.getTargetType(), targetId);
            result.computeIfAbsent(targetKey, ignored -> new ArrayList<>())
                    .add(toPrerequisiteNode(cp, false));
        }
        return result;
    }

    private Map<ConceptKey, List<PrerequisiteNodeResponse>> indexUnlocksBySource(
            List<ConceptPrerequisite> allPrereqs) {
        Map<ConceptKey, List<PrerequisiteNodeResponse>> result = new HashMap<>();
        for (ConceptPrerequisite cp : allPrereqs) {
            if (!isEdgeActive(cp)) {
                continue;
            }
            UUID targetId = cp.resolveTargetId();
            UUID prereqId = cp.resolvePrerequisiteId();
            if (targetId == null || prereqId == null) {
                continue;
            }
            ConceptKey sourceKey = new ConceptKey(cp.getPrerequisiteType(), prereqId);
            result.computeIfAbsent(sourceKey, ignored -> new ArrayList<>())
                    .add(toPrerequisiteNode(cp, true));
        }
        return result;
    }

    private boolean isEdgeActive(ConceptPrerequisite cp) {
        boolean targetActive = switch (cp.getTargetType()) {
            case SKILL -> cp.getTargetSkill() != null;
            case TOPIC -> cp.getTargetTopic() != null && cp.getTargetTopic().isActive();
            case SUBTOPIC -> cp.getTargetSubtopic() != null && cp.getTargetSubtopic().isActive()
                    && cp.getTargetSubtopic().getTopic().isActive();
        };
        boolean sourceActive = switch (cp.getPrerequisiteType()) {
            case SKILL -> cp.getPrerequisiteSkill() != null;
            case TOPIC -> cp.getPrerequisiteTopic() != null && cp.getPrerequisiteTopic().isActive();
            case SUBTOPIC -> cp.getPrerequisiteSubtopic() != null && cp.getPrerequisiteSubtopic().isActive()
                    && cp.getPrerequisiteSubtopic().getTopic().isActive();
        };
        return targetActive && sourceActive;
    }

    private PrerequisiteNodeResponse toPrerequisiteNode(ConceptPrerequisite cp, boolean targetAsNode) {
        ConceptType type = targetAsNode ? cp.getTargetType() : cp.getPrerequisiteType();
        return switch (type) {
            case SKILL -> {
                Skill s = targetAsNode ? cp.getTargetSkill() : cp.getPrerequisiteSkill();
                yield new PrerequisiteNodeResponse(
                        s.getId(),
                        ConceptType.SKILL,
                        toSlug(s.getName()),
                        s.getName(),
                        cp.getStrength(),
                        cp.getRationale()
                );
            }
            case TOPIC -> {
                SkillTopic t = targetAsNode ? cp.getTargetTopic() : cp.getPrerequisiteTopic();
                yield new PrerequisiteNodeResponse(
                        t.getId(),
                        ConceptType.TOPIC,
                        t.getSlug(),
                        t.getName(),
                        cp.getStrength(),
                        cp.getRationale()
                );
            }
            case SUBTOPIC -> {
                SkillSubtopic st = targetAsNode ? cp.getTargetSubtopic() : cp.getPrerequisiteSubtopic();
                yield new PrerequisiteNodeResponse(
                        st.getId(),
                        ConceptType.SUBTOPIC,
                        st.getSlug(),
                        st.getName(),
                        cp.getStrength(),
                        cp.getRationale()
                );
            }
        };
    }

    private List<DependencyEdge> toDependencyEdges(List<ConceptPrerequisite> allPrereqs) {
        List<DependencyEdge> edges = new ArrayList<>(allPrereqs.size());
        for (ConceptPrerequisite cp : allPrereqs) {
            if (!isEdgeActive(cp)) {
                continue;
            }
            UUID targetId = cp.resolveTargetId();
            UUID prereqId = cp.resolvePrerequisiteId();
            if (targetId != null && prereqId != null) {
                edges.add(new DependencyEdge(
                        new ConceptKey(cp.getTargetType(), targetId),
                        new ConceptKey(cp.getPrerequisiteType(), prereqId),
                        cp.getStrength()
                ));
            }
        }
        return edges;
    }

    private QuestionCounts loadQuestionCounts() {
        Map<UUID, Long> skillCounts = new HashMap<>();
        Map<UUID, Long> topicCounts = new HashMap<>();
        Map<UUID, Long> subtopicCounts = new HashMap<>();
        for (QuestionRepository.TaxonomyQuestionCount row : questionRepository.countActiveGroupedByTaxonomy()) {
            skillCounts.merge(row.getSkillId(), row.getQuestionCount(), Long::sum);
            if (row.getTopicId() != null) {
                topicCounts.merge(row.getTopicId(), row.getQuestionCount(), Long::sum);
            }
            if (row.getSubtopicId() != null) {
                subtopicCounts.merge(row.getSubtopicId(), row.getQuestionCount(), Long::sum);
            }
        }
        return new QuestionCounts(skillCounts, topicCounts, subtopicCounts);
    }

    private String toSlug(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }

    private record QuestionCounts(
            Map<UUID, Long> skillCounts,
            Map<UUID, Long> topicCounts,
            Map<UUID, Long> subtopicCounts
    ) {
    }
}
