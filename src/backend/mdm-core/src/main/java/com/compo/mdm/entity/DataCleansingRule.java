package com.compo.mdm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "data_cleansing_rules")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataCleansingRule {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false, length = 50)
    private RuleType ruleType;

    @Enumerated(EnumType.STRING)
    @Column(name = "applies_to", nullable = false, length = 50)
    @Builder.Default
    private AppliesTo appliesTo = AppliesTo.ALL;

    @Column(name = "rule_config", nullable = false, columnDefinition = "TEXT")
    private String ruleConfig; // JSON as String for H2 compatibility

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "priority", nullable = false)
    @Builder.Default
    private Integer priority = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id")
    private Model model;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "data_source_id")
    private DataSource dataSource;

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

    public enum RuleType {
        VALIDATION,      // Валидация данных
        NORMALIZATION,   // Нормализация (trim, case, format)
        DEDUPLICATION,   // Определение дублей
        FILTERING       // Фильтрация данных
    }

    public enum AppliesTo {
        ALL,            // Ко всем этапам
        RAW_DATA,       // К необработанным данным
        MAPPED_DATA,    // К данным после маппинга
        TRANSFORMED_DATA // К данным после трансформации
    }
}
