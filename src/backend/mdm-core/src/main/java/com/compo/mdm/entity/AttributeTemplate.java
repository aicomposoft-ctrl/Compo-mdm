package com.compo.mdm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "attribute_templates", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"name", "created_by"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttributeTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "data_type", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private Attribute.AttributeType dataType;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "validation_rules", columnDefinition = "TEXT")
    private String validationRulesJson; // JSON object as string

    @Column(length = 50)
    private String unit;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "usage_count", nullable = false)
    @Builder.Default
    private Integer usageCount = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
