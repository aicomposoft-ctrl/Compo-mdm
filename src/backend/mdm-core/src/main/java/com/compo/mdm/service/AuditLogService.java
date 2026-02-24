package com.compo.mdm.service;

import com.compo.mdm.dto.AuditLogResponse;
import com.compo.mdm.entity.AuditLog;
import com.compo.mdm.repository.AuditLogRepository;
import com.compo.mdm.security.SecurityUtils;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public void logAction(
            AuditLog.ActionType actionType,
            AuditLog.EntityType entityType,
            UUID entityId,
            String entityName,
            UUID modelId,
            Map<String, Object> changes
    ) {
        logAction(actionType, entityType, entityId, entityName, modelId, changes, null);
    }

    @Transactional
    public void logAction(
            AuditLog.ActionType actionType,
            AuditLog.EntityType entityType,
            UUID entityId,
            String entityName,
            UUID modelId,
            Map<String, Object> changes,
            HttpServletRequest request
    ) {
        try {
            UUID userId = null;
            String username = null;
            try {
                userId = SecurityUtils.getCurrentUserId();
                username = SecurityUtils.getCurrentUsername();
            } catch (Exception e) {
                // User not authenticated, log as anonymous
                log.debug("Audit log: user not authenticated");
            }

            String ipAddress = getClientIpAddress(request);
            String userAgent = request != null ? request.getHeader("User-Agent") : null;
            UUID tenantId = SecurityUtils.getCurrentTenantId().orElse(null);

            String changesJson = null;
            if (changes != null && !changes.isEmpty()) {
                try {
                    changesJson = objectMapper.writeValueAsString(changes);
                } catch (Exception e) {
                    log.warn("Failed to serialize changes to JSON", e);
                }
            }

            AuditLog auditLog = AuditLog.builder()
                    .userId(userId)
                    .username(username)
                    .actionType(actionType)
                    .entityType(entityType)
                    .entityId(entityId)
                    .entityName(entityName)
                    .modelId(modelId)
                    .changes(changesJson)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .tenantId(tenantId)
                    .build();

            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            // Don't fail the main operation if audit logging fails
            log.error("Failed to log audit action", e);
        }
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAuditLogs(
            AuditLog.EntityType entityType,
            UUID entityId,
            UUID userId,
            UUID modelId,
            AuditLog.ActionType actionType,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable
    ) {
        Page<AuditLog> logs = auditLogRepository.search(
                entityType, entityId, userId, modelId, actionType, startDate, endDate, pageable
        );
        return logs.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getEntityHistory(AuditLog.EntityType entityType, UUID entityId) {
        List<AuditLog> logs = auditLogRepository.findEntityHistory(entityType, entityId);
        return logs.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public AuditLogResponse toResponse(AuditLog auditLog) {
        Map<String, Object> changes = null;
        if (auditLog.getChanges() != null) {
            try {
                changes = objectMapper.readValue(auditLog.getChanges(), new TypeReference<Map<String, Object>>() {});
            } catch (Exception e) {
                log.warn("Failed to parse changes JSON", e);
                changes = new HashMap<>();
            }
        }

        return AuditLogResponse.builder()
                .id(auditLog.getId())
                .userId(auditLog.getUserId())
                .username(auditLog.getUsername())
                .actionType(auditLog.getActionType())
                .entityType(auditLog.getEntityType())
                .entityId(auditLog.getEntityId())
                .entityName(auditLog.getEntityName())
                .modelId(auditLog.getModelId())
                .changes(changes)
                .ipAddress(auditLog.getIpAddress())
                .userAgent(auditLog.getUserAgent())
                .createdAt(auditLog.getCreatedAt())
                .build();
    }

    private String getClientIpAddress(HttpServletRequest request) {
        if (request == null) {
            return null;
        }

        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            // X-Forwarded-For can contain multiple IPs, take the first one
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }
}
