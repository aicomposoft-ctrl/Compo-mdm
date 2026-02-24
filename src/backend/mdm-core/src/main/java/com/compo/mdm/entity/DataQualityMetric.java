package com.compo.mdm.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "data_quality_metrics", indexes = {
    @Index(name = "idx_dq_metrics_model", columnList = "model_id"),
    @Index(name = "idx_dq_metrics_type", columnList = "type"),
    @Index(name = "idx_dq_metrics_active", columnList = "model_id, is_active")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataQualityMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private Model model;

    @Column(nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private Type type;

    @Column(nullable = false, precision = 3, scale = 2)
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "1.0")
    private BigDecimal weight;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String config; // JSON string

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public enum Type {
        COMPLETENESS,
        ACCURACY,
        CONSISTENCY,
        TIMELINESS,
        UNIQUENESS,
        VALIDITY
    }
}
