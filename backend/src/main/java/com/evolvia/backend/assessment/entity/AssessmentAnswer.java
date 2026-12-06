package com.evolvia.backend.assessment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "assessment_answers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class AssessmentAnswer {

    @EmbeddedId
    private AssessmentAnswerId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("attemptId")
    @JoinColumn(name = "attempt_id", nullable = false)
    private AssessmentAttempt attempt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("questionId")
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Builder.Default
    @Column(name = "question_version", nullable = false, updatable = false)
    private Integer questionVersion = 1;

    @Column(name = "selected_option_id", length = 30)
    private String selectedOptionId;

    @Column(name = "is_correct")
    private Boolean isCorrect;

    public void recordEvaluation(String selectedOptionId, boolean isCorrect) {
        this.selectedOptionId = selectedOptionId;
        this.isCorrect = isCorrect;
    }
}

