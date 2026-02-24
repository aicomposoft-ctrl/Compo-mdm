package com.compo.mdm.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "data_quality_scores", indexes = {
    @Index(name = "idx_dq_scores_record", columnList = "record_id"),
    @Index(name = "idx_dq_scores_model", columnList = "model_id"),
    @Index(name = "idx_dq_scores_calculated", columnList = "calculated_at"),
    @Index(name = "idx_dq_scores_overall", columnList = "model_id, overall_score")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataQualityScore {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "record_id", nullable = false, unique = true)
    private Record record;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private Model model;

    @Column(name = "overall_score", nullable = false, precision = 5, scale = 2)
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "100.0")
    private BigDecimal overallScore;

    @Column(name = "metric_scores", nullable = false, columnDefinition = "TEXT")
    private String metricScores; // JSON: {metricId: score}

    @CreationTimestamp
    @Column(name = "calculated_at", nullable = false, updatable = false)
    private LocalDateTime calculatedAt;
}
