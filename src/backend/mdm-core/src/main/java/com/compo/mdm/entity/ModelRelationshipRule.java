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
@Table(name = "model_relationship_rules", uniqueConstraints = {
    @UniqueConstraint(
        columnNames = {"source_model_id", "target_model_id", "relationship_type_id"},
        name = "model_rules_source_target_type_unique"
    )
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelRelationshipRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_model_id", nullable = false)
    private Model sourceModel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_model_id", nullable = false)
    private Model targetModel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "relationship_type_id", nullable = false)
    private RelationshipType relationshipType;

    @Column(nullable = false)
    @Builder.Default
    private Boolean allowed = true;

    @Column(name = "max_connections")
    private Integer maxConnections; // NULL = без ограничений

    @Column(name = "validation_rules", columnDefinition = "TEXT")
    private String validationRules; // JSON

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
