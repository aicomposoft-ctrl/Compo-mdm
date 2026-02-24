package com.compo.mdm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "mapping_executions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MappingExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mapping_id", nullable = false)
    private DataMapping mapping;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "raw_data_record_id")
    private RawDataRecord rawDataRecord;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    @Builder.Default
    private Status status = Status.PENDING;

    @Column(name = "source_data", columnDefinition = "TEXT")
    private String sourceData; // JSON as String for H2 compatibility

    @Column(name = "mapped_data", columnDefinition = "TEXT")
    private String mappedData; // JSON as String for H2 compatibility

    @Column(name = "transformed_data", columnDefinition = "TEXT")
    private String transformedData; // JSON as String for H2 compatibility

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "execution_metadata", columnDefinition = "TEXT")
    private String executionMetadata; // JSON as String for H2 compatibility

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_record_id")
    private Record createdRecord;

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum Status {
        PENDING,      // Ожидает выполнения
        PROCESSING,   // В процессе выполнения
        SUCCESS,      // Успешно выполнено
        ERROR,        // Ошибка при выполнении
        SKIPPED       // Пропущено (не соответствует правилам)
    }
}
