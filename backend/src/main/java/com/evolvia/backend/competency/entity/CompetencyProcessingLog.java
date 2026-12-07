package com.evolvia.backend.competency.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "competency_processing_log")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class CompetencyProcessingLog {

    @EmbeddedId
    private CompetencyProcessingLogId id;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;
}
