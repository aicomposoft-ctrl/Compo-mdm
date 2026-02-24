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
@Table(name = "duplicate_matching_rules", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"model_id", "attribute_name"})
}, indexes = {
    @Index(name = "idx_duplicate_matching_rules_model", columnList = "model_id"),
    @Index(name = "idx_duplicate_matching_rules_active", columnList = "is_active")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DuplicateMatchingRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private Model model;

    @Column(name = "attribute_name", nullable = false, length = 255)
    private String attributeName;

    @Column(nullable = false)
    @Builder.Default
    private Float weight = 1.0f;

    @Column(nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Algorithm algorithm = Algorithm.EXACT;

    @Column(nullable = false)
    @Builder.Default
    private Float threshold = 0.8f;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public enum Algorithm {
        EXACT,          // Точное совпадение
        FUZZY,          // Нечеткое совпадение
        LEVENSHTEIN,    // Расстояние Левенштейна
        JARO_WINKLER,   // Jaro-Winkler расстояние
        CONTAINS        // Содержит подстроку
    }
}
