package com.compo.mdm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "audit_log", indexes = {
    @Index(name = "idx_audit_log_user", columnList = "user_id"),
    @Index(name = "idx_audit_log_entity", columnList = "entity_type, entity_id"),
    @Index(name = "idx_audit_log_model", columnList = "model_id"),
    @Index(name = "idx_audit_log_action", columnList = "action_type"),
    @Index(name = "idx_audit_log_created_at", columnList = "created_at")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "username", length = 255)
    private String username;

    @Column(name = "action_type", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private ActionType actionType;

    @Column(name = "entity_type", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private EntityType entityType;

    @Column(name = "entity_id")
    private UUID entityId;

    @Column(name = "entity_name", length = 255)
    private String entityName;

    @Column(name = "model_id")
    private UUID modelId;

    @Column(name = "changes", columnDefinition = "TEXT")
    private String changes; // JSON object as string

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", columnDefinition = "TEXT")
    private String userAgent;

    @Column(name = "tenant_id")
    private UUID tenantId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public enum ActionType {
        CREATE, UPDATE, DELETE, VIEW, EXPORT, IMPORT,
        LOGIN, LOGOUT, APPROVE, REJECT, RESTORE, MERGE
    }

    public enum EntityType {
        MODEL, RECORD, ATTRIBUTE, TAXONOMY, TAXONOMY_CATEGORY,
        USER, RECORD_HIERARCHY, RECORD_VERSION, SAVED_FILTER, DATA_SOURCE,
        ROLE, PERMISSION, USER_ROLE, MODEL_PERMISSION, ROLE_DELEGATION,
        WORKFLOW, WORKFLOW_STEP, WORKFLOW_INSTANCE, WORKFLOW_APPROVAL, CHANGE_REQUEST,
        DATA_QUALITY_METRIC, DATA_QUALITY_SCORE, DATA_STEWARD, QUALITY_IMPROVEMENT_PLAN,
        RELATIONSHIP, RELATIONSHIP_TYPE, MODEL_RELATIONSHIP_RULE, ATTRIBUTE_TEMPLATE
    }
}
