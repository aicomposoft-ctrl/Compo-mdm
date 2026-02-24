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
@Table(name = "relationships", indexes = {
    @Index(name = "idx_relationships_source", columnList = "source_record_id, deleted_at"),
    @Index(name = "idx_relationships_target", columnList = "target_record_id, deleted_at"),
    @Index(name = "idx_relationships_type", columnList = "relationship_type_id"),
    @Index(name = "idx_relationships_created", columnList = "created_at")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Relationship {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_record_id", nullable = false)
    private Record sourceRecord;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_record_id", nullable = false)
    private Record targetRecord;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "relationship_type_id", nullable = false)
    private RelationshipType relationshipType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Direction direction;

    @Column(columnDefinition = "TEXT")
    private String metadata; // JSON

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt; // Soft delete

    public enum Direction {
        FORWARD,
        REVERSE,
        BIDIRECTIONAL
    }
}
