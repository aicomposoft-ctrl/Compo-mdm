package com.compo.mdm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "data_sources")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataSource {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 50)
    private SourceType sourceType;

    @Column(name = "connection_config", columnDefinition = "TEXT")
    private String connectionConfig; // JSON as String for H2 compatibility

    @Column(name = "metadata", columnDefinition = "TEXT")
    private String metadata; // JSON as String for H2 compatibility

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    @Builder.Default
    private Status status = Status.INACTIVE;

    @Column(name = "last_sync_at")
    private LocalDateTime lastSyncAt;

    @Column(name = "sync_schedule", length = 255)
    private String syncSchedule; // Cron expression

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_by")
    private UUID updatedBy;

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public enum SourceType {
        FILE,        // Файлы (CSV, Excel, JSON, XML)
        DATABASE,    // Базы данных (PostgreSQL, MySQL, Oracle, etc.)
        API,         // REST API, SOAP API
        STREAM       // Потоковые данные (Kafka, RabbitMQ, etc.)
    }

    public enum Status {
        INACTIVE,    // Неактивен
        ACTIVE,      // Активен и работает
        ERROR,       // Ошибка при последней синхронизации
        PAUSED       // Приостановлен
    }
}
