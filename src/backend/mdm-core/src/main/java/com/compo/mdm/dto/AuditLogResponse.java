package com.compo.mdm.dto;

import com.compo.mdm.entity.AuditLog;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {
    private UUID id;
    private UUID userId;
    private String username;
    private AuditLog.ActionType actionType;
    private AuditLog.EntityType entityType;
    private UUID entityId;
    private String entityName;
    private UUID modelId;
    private Map<String, Object> changes; // Parsed JSON
    private String ipAddress;
    private String userAgent;
    private LocalDateTime createdAt;
}
