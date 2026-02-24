package com.compo.mdm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "record_hierarchy_parents", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"record_id", "parent_record_id", "hierarchy_type"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecordHierarchyParent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "record_id", nullable = false)
    private Record record;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_record_id", nullable = false)
    private Record parentRecord;

    @Column(name = "hierarchy_type", nullable = false, length = 50)
    private String hierarchyType;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
