package com.compo.mdm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "data_cleansing_executions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataCleansingExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cleansing_rule_id", nullable = false)
    private DataCleansingRule cleansingRule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "raw_data_record_id")
    private RawDataRecord rawDataRecord;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mapping_execution_id")
    private MappingExecution mappingExecution;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    @Builder.Default
    private Status status = Status.PENDING;

    @Column(name = "input_data", columnDefinition = "TEXT")
    private String inputData; // JSON as String for H2 compatibility

    @Column(name = "output_data", columnDefinition = "TEXT")
    private String outputData; // JSON as String for H2 compatibility

    @Column(name = "changes_applied", columnDefinition = "TEXT")
    private String changesApplied; // JSON as String for H2 compatibility

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "execution_metadata", columnDefinition = "TEXT")
    private String executionMetadata; // JSON as String for H2 compatibility

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "executed_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime executedAt = LocalDateTime.now();

    public enum Status {
        PENDING,    // Ожидает применения
        APPLIED,    // Применено успешно
        SKIPPED,    // Пропущено (не соответствует условиям)
        ERROR       // Ошибка при применении
    }
}
