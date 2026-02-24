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
@Table(name = "duplicate_records", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"duplicate_group_id", "record_id"})
}, indexes = {
    @Index(name = "idx_duplicate_records_group", columnList = "duplicate_group_id"),
    @Index(name = "idx_duplicate_records_record", columnList = "record_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DuplicateRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "duplicate_group_id", nullable = false)
    private DuplicateGroup duplicateGroup;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "record_id", nullable = false)
    private Record record;

    @Column(name = "is_golden", nullable = false)
    @Builder.Default
    private Boolean isGolden = false;

    @Column(name = "similarity_details", columnDefinition = "TEXT")
    private String similarityDetails; // JSON object as string

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
