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
@Table(name = "record_hierarchies", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"record_id", "hierarchy_type"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordHierarchy {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "record_id", nullable = false)
    private Record record;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_record_id")
    private Record parentRecord;

    @Column(name = "hierarchy_type", length = 50)
    private String hierarchyType;

    @Column(nullable = false)
    @Builder.Default
    private Integer level = 0;

    @Column(columnDefinition = "TEXT")
    private String path;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
