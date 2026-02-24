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
@Table(name = "model_layouts", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"model_id"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelLayout {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false, unique = true)
    private Model model;

    @Column(name = "model_position_x", nullable = false)
    @Builder.Default
    private Float modelPositionX = 960.0f;

    @Column(name = "model_position_y", nullable = false)
    @Builder.Default
    private Float modelPositionY = 540.0f;

    @Column(name = "attribute_positions", columnDefinition = "TEXT", nullable = false)
    @Builder.Default
    private String attributePositionsJson = "{}"; // JSON: { "attr-id": { "x": 100, "y": 100 } }

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "created_by")
    private UUID createdBy;
}
