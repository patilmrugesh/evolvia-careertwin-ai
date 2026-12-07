package com.evolvia.backend.competency.entity;

import com.evolvia.backend.assessment.dto.EvidenceStatus;
import com.evolvia.backend.assessment.entity.AssessmentAttempt;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "student_competency_events")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentCompetencyEvent {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private StudentCompetencyProfile profile;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private AssessmentAttempt attempt;

    @Column(name = "prior_proficiency", precision = 5, scale = 2)
    private BigDecimal priorProficiency;

    @Column(name = "new_proficiency", precision = 5, scale = 2)
    private BigDecimal newProficiency;

    @Enumerated(EnumType.STRING)
    @Column(name = "prior_evidence_status", nullable = false, length = 30)
    private EvidenceStatus priorEvidenceStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_evidence_status", nullable = false, length = 30)
    private EvidenceStatus newEvidenceStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "trend", nullable = false, length = 30)
    private CompetencyTrend trend;

    @Column(name = "explanation_code", nullable = false, length = 60)
    private String explanationCode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "explanation_params", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> explanationParams;

    @Column(name = "algorithm_version", nullable = false, length = 40)
    private String algorithmVersion;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        if (this.createdAt == null) {
            this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        }
    }
}
