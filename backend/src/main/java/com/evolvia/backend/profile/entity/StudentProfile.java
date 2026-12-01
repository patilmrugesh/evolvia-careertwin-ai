package com.evolvia.backend.profile.entity;

import com.evolvia.backend.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Student profile entity mapped 1:1 to {@link User} via shared primary key {@code user_id}.
 *
 * <p>{@code selfReportedSkills} stores skills declared by the student during
 * onboarding/settings and remains strictly separate from assessment-validated
 * competency scores (introduced in V0.3+).
 */
@Entity
@Table(name = "student_profiles")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class StudentProfile {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "college", nullable = false, length = 200)
    private String college;

    @Column(name = "branch", nullable = false, length = 120)
    private String branch;

    @Column(name = "academic_year", nullable = false)
    private Integer academicYear;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "interests", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<String> interests = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "self_reported_skills", nullable = false, columnDefinition = "jsonb")
    @Builder.Default
    private List<String> selfReportedSkills = new ArrayList<>();

    @Column(name = "goals", nullable = false, columnDefinition = "text")
    private String goals;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public void updateDetails(String fullName,
                              String college,
                              String branch,
                              Integer academicYear,
                              List<String> interests,
                              List<String> selfReportedSkills,
                              String goals) {
        this.fullName = fullName;
        this.college = college;
        this.branch = branch;
        this.academicYear = academicYear;
        this.interests = new ArrayList<>(interests);
        this.selfReportedSkills = new ArrayList<>(selfReportedSkills);
        this.goals = goals;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}

