package com.compo.mdm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "raw_data_records")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RawDataRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "data_source_id", nullable = false)
    private DataSource dataSource;

    @Column(name = "raw_data", nullable = false, columnDefinition = "TEXT")
    private String rawData; // JSON as String for H2 compatibility

    @Column(name = "metadata", columnDefinition = "TEXT")
    private String metadata; // JSON as String for H2 compatibility

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    @Builder.Default
    private Status status = Status.PENDING;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "processed_record_id")
    private Record processedRecord;

    @Column(name = "processing_metadata", columnDefinition = "TEXT")
    private String processingMetadata; // JSON as String for H2 compatibility

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public enum Status {
        PENDING,      // Ожидает обработки
        PROCESSING,   // В процессе обработки
        PROCESSED,    // Обработано успешно
        ERROR,        // Ошибка при обработке
        SKIPPED       // Пропущено (не соответствует правилам)
    }
}
