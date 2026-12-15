package com.evolvia.backend.diagnostic.entity;

import com.evolvia.backend.career.entity.CareerRole;
import com.evolvia.backend.user.entity.User;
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

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "reassessment_plans")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class ReassessmentPlan {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id")
    private CareerRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ReassessmentPlanStatus status;

    @Column(name = "algorithm_version", nullable = false, length = 64)
    private String algorithmVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "freshness_status", nullable = false, length = 32)
    private FreshnessStatus freshnessStatus;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "freshness_summary", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> freshnessSummary;

    @Column(name = "requested_question_count", nullable = false)
    private int requestedQuestionCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    public void markStarted(Instant when, FreshnessStatus verifiedFreshness, Map<String, Object> verifiedSummary) {
        this.status = ReassessmentPlanStatus.STARTED;
        this.startedAt = when;
        this.freshnessStatus = verifiedFreshness;
        this.freshnessSummary = verifiedSummary;
    }

    public void markCompleted(Instant when) {
        this.status = ReassessmentPlanStatus.COMPLETED;
        this.completedAt = when;
    }
}
