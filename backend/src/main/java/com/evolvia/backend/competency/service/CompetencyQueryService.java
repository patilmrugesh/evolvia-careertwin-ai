package com.evolvia.backend.competency.service;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.career.repository.SkillRepository;
import com.evolvia.backend.common.exception.ResourceNotFoundException;
import com.evolvia.backend.competency.config.CompetencyProperties;
import com.evolvia.backend.competency.dto.CompetencyDetailResponse;
import com.evolvia.backend.competency.dto.CompetencyEventDto;
import com.evolvia.backend.competency.dto.CompetencyEventPageResponse;
import com.evolvia.backend.competency.dto.CompetencyOverviewResponse;
import com.evolvia.backend.competency.dto.CompetencyProfileDto;
import com.evolvia.backend.competency.entity.CompetencyTrend;
import com.evolvia.backend.competency.entity.ConceptGranularity;
import com.evolvia.backend.competency.entity.ProficiencyBand;
import com.evolvia.backend.competency.entity.StudentCompetencyEvent;
import com.evolvia.backend.competency.entity.StudentCompetencyProfile;
import com.evolvia.backend.competency.repository.CompetencyProcessingLogRepository;
import com.evolvia.backend.competency.repository.StudentCompetencyEventRepository;
import com.evolvia.backend.competency.repository.StudentCompetencyProfileRepository;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import com.evolvia.backend.taxonomy.repository.SkillSubtopicRepository;
import com.evolvia.backend.taxonomy.repository.SkillTopicRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CompetencyQueryService {

    private static final int MAX_PAGE_SIZE = 50;

    private final SkillRepository skillRepository;
    private final SkillTopicRepository skillTopicRepository;
    private final SkillSubtopicRepository skillSubtopicRepository;
    private final StudentCompetencyProfileRepository profileRepository;
    private final StudentCompetencyEventRepository eventRepository;
    private final CompetencyProcessingLogRepository processingLogRepository;
    private final CompetencyProperties competencyProperties;

    public CompetencyOverviewResponse getOverview(UUID userId) {
        String version = competencyProperties.getAlgorithmVersion();
        List<Skill> allSkills = skillRepository.findAllByOrderByNameAsc();
        Map<UUID, StudentCompetencyProfile> bySkillId = new HashMap<>();
        for (StudentCompetencyProfile p : profileRepository
                .findByUserIdAndAlgorithmVersionAndIsActiveTrueAndGranularityOrderBySkillNameAsc(
                        userId, version, ConceptGranularity.SKILL)) {
            bySkillId.put(p.getSkill().getId(), p);
        }

        List<CompetencyProfileDto> skillDtos = new ArrayList<>(allSkills.size());
        int measuredCount = 0;
        int improvingCount = 0;
        int decliningCount = 0;

        for (Skill skill : allSkills) {
            StudentCompetencyProfile p = bySkillId.get(skill.getId());
            if (p != null) {
                CompetencyProfileDto dto = toDto(p);
                skillDtos.add(dto);
                if (dto.evidenceStatus() == EvidenceStatus.MEASURED) {
                    measuredCount++;
                }
                if (dto.trend() == CompetencyTrend.IMPROVING) {
                    improvingCount++;
                } else if (dto.trend() == CompetencyTrend.DECLINING) {
                    decliningCount++;
                }
            } else {
                int totalTopics = (int) skillTopicRepository.countBySkillIdAndActiveTrue(skill.getId());
                skillDtos.add(unknownDto(skill.getId(), skill.getName(), ConceptGranularity.SKILL, totalTopics));
            }
        }

        List<CompetencyEventDto> recentEvents = eventRepository
                .findByProfileUserIdAndAlgorithmVersionOrderByCreatedAtDescIdDesc(userId, version, PageRequest.of(0, 10))
                .getContent()
                .stream()
                .map(this::toEventDto)
                .toList();

        boolean reconstructionPending = processingLogRepository
                .existsUnprocessedSubmittedAttemptForUser(userId, version);

        return new CompetencyOverviewResponse(
                competencyProperties.getAlgorithmVersion(),
                allSkills.size(),
                measuredCount,
                improvingCount,
                decliningCount,
                reconstructionPending,
                skillDtos,
                recentEvents
        );
    }

    public CompetencyDetailResponse getSkillProfile(UUID userId, UUID skillId) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("SKILL_NOT_FOUND", "Skill not found"));

        String version = competencyProperties.getAlgorithmVersion();
        StudentCompetencyProfile profile = profileRepository
                .findByUserIdAndAlgorithmVersionAndIsActiveTrueAndGranularityAndSkillId(
                        userId, version, ConceptGranularity.SKILL, skillId)
                .orElse(null);

        int totalTopics = (int) skillTopicRepository.countBySkillIdAndActiveTrue(skillId);
        CompetencyProfileDto profileDto = profile != null
                ? toDto(profile)
                : unknownDto(skill.getId(), skill.getName(), ConceptGranularity.SKILL, totalTopics);

        Map<UUID, StudentCompetencyProfile> topicProfiles = new HashMap<>();
        for (StudentCompetencyProfile tp : profileRepository
                .findByUserIdAndAlgorithmVersionAndIsActiveTrueAndGranularityAndTopicSkillId(
                        userId, version, ConceptGranularity.TOPIC, skillId)) {
            topicProfiles.put(tp.getTopic().getId(), tp);
        }

        List<SkillTopic> topics = skillTopicRepository.findBySkillIdAndActiveTrueOrderByDisplayOrderAsc(skillId);
        List<CompetencyProfileDto> childDtos = topics.stream()
                .map(t -> {
                    StudentCompetencyProfile tp = topicProfiles.get(t.getId());
                    return tp != null ? toDto(tp) : unknownDto(t.getId(), t.getName(), ConceptGranularity.TOPIC, 1);
                })
                .toList();

        List<CompetencyEventDto> events = profile != null
                ? eventRepository.findTop20ByProfileIdOrderByCreatedAtDescIdDesc(profile.getId())
                        .stream().map(this::toEventDto).toList()
                : List.of();

        return new CompetencyDetailResponse(profileDto, childDtos, events);
    }

    public CompetencyDetailResponse getTopicProfile(UUID userId, UUID topicId) {
        SkillTopic topic = skillTopicRepository.findById(topicId)
                .orElseThrow(() -> new ResourceNotFoundException("TOPIC_NOT_FOUND", "Topic not found"));

        String version = competencyProperties.getAlgorithmVersion();
        StudentCompetencyProfile profile = profileRepository
                .findByUserIdAndAlgorithmVersionAndIsActiveTrueAndGranularityAndTopicId(
                        userId, version, ConceptGranularity.TOPIC, topicId)
                .orElse(null);

        CompetencyProfileDto profileDto = profile != null
                ? toDto(profile)
                : unknownDto(topic.getId(), topic.getName(), ConceptGranularity.TOPIC, 1);

        Map<UUID, StudentCompetencyProfile> subtopicProfiles = new HashMap<>();
        for (StudentCompetencyProfile sp : profileRepository
                .findByUserIdAndAlgorithmVersionAndIsActiveTrueAndGranularityAndSubtopicTopicId(
                        userId, version, ConceptGranularity.SUBTOPIC, topicId)) {
            subtopicProfiles.put(sp.getSubtopic().getId(), sp);
        }

        List<SkillSubtopic> subtopics = skillSubtopicRepository.findByTopicIdAndActiveTrueOrderByDisplayOrderAsc(topicId);
        List<CompetencyProfileDto> childDtos = subtopics.stream()
                .map(st -> {
                    StudentCompetencyProfile sp = subtopicProfiles.get(st.getId());
                    return sp != null ? toDto(sp) : unknownDto(st.getId(), st.getName(), ConceptGranularity.SUBTOPIC, 1);
                })
                .toList();

        List<CompetencyEventDto> events = profile != null
                ? eventRepository.findTop20ByProfileIdOrderByCreatedAtDescIdDesc(profile.getId())
                        .stream().map(this::toEventDto).toList()
                : List.of();

        return new CompetencyDetailResponse(profileDto, childDtos, events);
    }

    public CompetencyDetailResponse getSubtopicProfile(UUID userId, UUID subtopicId) {
        SkillSubtopic subtopic = skillSubtopicRepository.findById(subtopicId)
                .orElseThrow(() -> new ResourceNotFoundException("SUBTOPIC_NOT_FOUND", "Subtopic not found"));

        String version = competencyProperties.getAlgorithmVersion();
        StudentCompetencyProfile profile = profileRepository
                .findByUserIdAndAlgorithmVersionAndIsActiveTrueAndGranularityAndSubtopicId(
                        userId, version, ConceptGranularity.SUBTOPIC, subtopicId)
                .orElse(null);

        CompetencyProfileDto profileDto = profile != null
                ? toDto(profile)
                : unknownDto(subtopic.getId(), subtopic.getName(), ConceptGranularity.SUBTOPIC, 1);

        List<CompetencyEventDto> events = profile != null
                ? eventRepository.findTop20ByProfileIdOrderByCreatedAtDescIdDesc(profile.getId())
                        .stream().map(this::toEventDto).toList()
                : List.of();

        return new CompetencyDetailResponse(profileDto, List.of(), events);
    }

    public CompetencyEventPageResponse getEvents(
            UUID userId,
            ConceptGranularity granularity,
            int page,
            int size) {
        if (page < 0) {
            throw new IllegalArgumentException("page must be >= 0");
        }
        int clampedSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        PageRequest pageable = PageRequest.of(page, clampedSize);
        String version = competencyProperties.getAlgorithmVersion();
        Page<StudentCompetencyEvent> result = granularity != null
                ? eventRepository.findByProfileUserIdAndAlgorithmVersionAndProfileGranularityOrderByCreatedAtDescIdDesc(
                        userId, version, granularity, pageable)
                : eventRepository.findByProfileUserIdAndAlgorithmVersionOrderByCreatedAtDescIdDesc(
                        userId, version, pageable);

        return new CompetencyEventPageResponse(
                result.getContent().stream().map(this::toEventDto).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    private CompetencyProfileDto toDto(StudentCompetencyProfile p) {
        return new CompetencyProfileDto(
                p.conceptId(),
                p.conceptName(),
                p.getGranularity(),
                p.getProficiencyScore(),
                p.getEvidenceStatus(),
                p.getProficiencyBand(),
                p.getTrend(),
                p.getConsistencyScore(),
                p.getDistinctQuestionGroups(),
                p.getEffectiveQuestionCount(),
                p.getCorrectCount(),
                p.getTotalAnswers(),
                p.getContributingAttempts(),
                p.getEasyCount(),
                p.getMediumCount(),
                p.getHardCount(),
                p.getCoveredTopics(),
                p.getTotalTopics(),
                p.getFirstAssessedAt(),
                p.getLastAssessedAt(),
                p.getAlgorithmVersion()
        );
    }

    private CompetencyProfileDto unknownDto(UUID conceptId, String conceptName, ConceptGranularity granularity, int totalTopics) {
        return new CompetencyProfileDto(
                conceptId,
                conceptName,
                granularity,
                null,
                EvidenceStatus.UNKNOWN,
                ProficiencyBand.UNVERIFIED,
                CompetencyTrend.INSUFFICIENT_HISTORY,
                null,
                0,
                BigDecimal.ZERO,
                0,
                0,
                0,
                0,
                0,
                0,
                0,
                totalTopics,
                null,
                null,
                competencyProperties.getAlgorithmVersion()
        );
    }

    private CompetencyEventDto toEventDto(StudentCompetencyEvent e) {
        StudentCompetencyProfile p = e.getProfile();
        String conceptName = p.conceptName();
        return new CompetencyEventDto(
                e.getId(),
                e.getAttempt().getId(),
                p.conceptId(),
                conceptName,
                p.getGranularity(),
                e.getPriorProficiency(),
                e.getNewProficiency(),
                e.getPriorEvidenceStatus(),
                e.getNewEvidenceStatus(),
                e.getTrend(),
                e.getExplanationCode(),
                CompetencyEvidenceService.renderExplanation(e.getExplanationCode(), conceptName, e.getExplanationParams()),
                e.getExplanationParams(),
                e.getAlgorithmVersion(),
                e.getCreatedAt()
        );
    }
}
