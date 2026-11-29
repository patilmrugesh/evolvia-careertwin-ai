package com.evolvia.backend.assessment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class StudentSkillScoreId implements Serializable {

    @Column(name = "attempt_id", nullable = false)
    private UUID attemptId;

    @Column(name = "skill_id", nullable = false)
    private UUID skillId;
}

