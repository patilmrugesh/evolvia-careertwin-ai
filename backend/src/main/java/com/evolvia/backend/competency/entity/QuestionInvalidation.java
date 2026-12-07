package com.evolvia.backend.competency.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "question_invalidations")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class QuestionInvalidation {

    @Id
    @Column(name = "question_id", nullable = false)
    private UUID questionId;

    @Column(name = "reason", nullable = false, columnDefinition = "text")
    private String reason;

    @Column(name = "invalidated_at", nullable = false)
    private Instant invalidatedAt;
}
