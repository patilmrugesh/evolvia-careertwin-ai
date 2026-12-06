package com.evolvia.backend.assessment.entity;

import com.evolvia.backend.career.entity.Skill;
import com.evolvia.backend.taxonomy.entity.SkillSubtopic;
import com.evolvia.backend.taxonomy.entity.SkillTopic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "questions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class Question {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "question_group_id", nullable = false, updatable = false)
    private UUID questionGroupId;

    @Builder.Default
    @Column(name = "version", nullable = false, updatable = false)
    private Integer version = 1;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "skill_id", nullable = false)
    private Skill skill;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topic_id")
    private SkillTopic topic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subtopic_id")
    private SkillSubtopic subtopic;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", nullable = false, length = 20)
    private Difficulty difficulty;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", nullable = false, length = 30)
    private QuestionType questionType = QuestionType.MCQ_SINGLE;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "provenance", nullable = false, length = 30)
    private QuestionProvenance provenance = QuestionProvenance.CURATED;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "review_status", nullable = false, length = 30)
    private QuestionReviewStatus reviewStatus = QuestionReviewStatus.PUBLISHED;

    @Column(name = "learning_objective", columnDefinition = "text")
    private String learningObjective;

    @Column(name = "prompt", nullable = false, columnDefinition = "text")
    private String prompt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "options", nullable = false, columnDefinition = "jsonb")
    private List<QuestionOption> options;

    @Column(name = "correct_option_id", nullable = false, length = 30)
    private String correctOptionId;

    @Column(name = "explanation", nullable = false, columnDefinition = "text")
    private String explanation;

    @Column(name = "active", nullable = false)
    private boolean active;

    @jakarta.persistence.PrePersist
    void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        if (this.questionGroupId == null) {
            this.questionGroupId = this.id;
        }
        if (this.version == null) {
            this.version = 1;
        }
        if (this.questionType == null) {
            this.questionType = QuestionType.MCQ_SINGLE;
        }
        if (this.provenance == null) {
            this.provenance = QuestionProvenance.CURATED;
        }
        if (this.reviewStatus == null) {
            this.reviewStatus = QuestionReviewStatus.PUBLISHED;
        }
    }

    public void markSuperseded() {
        this.reviewStatus = QuestionReviewStatus.SUPERSEDED;
    }
}

