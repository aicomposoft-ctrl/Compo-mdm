package com.compo.mdm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "attributes", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"model_id", "name"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Attribute {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private Model model;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private AttributeType type;

    @Column(nullable = false)
    @Builder.Default
    private Boolean required = false;

    @Column(name = "unique_constraint", nullable = false)
    @Builder.Default
    private Boolean uniqueConstraint = false;

    @Column(length = 50)
    private String unit;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reference_model_id")
    private Model referenceModel;

    @Column(name = "enum_values", columnDefinition = "TEXT")
    private String enumValues; // JSON array as string

    @Column(name = "composite_schema", columnDefinition = "TEXT")
    private String compositeSchema; // JSON object as string

    @Column(name = "default_value", columnDefinition = "TEXT")
    private String defaultValue; // JSON value as string

    @Column(name = "validation_rules", columnDefinition = "TEXT")
    private String validationRules; // JSON object as string

    @Column(columnDefinition = "TEXT")
    private String description;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public enum AttributeType {
        STRING,
        INTEGER,
        FLOAT,
        DATE,
        TIME,
        DATETIME,
        BOOLEAN,
        COMPOSITE,
        REFERENCE,
        REFERENCE_ARRAY,
        ENUM
    }
}
