package com.compo.mdm.controller;

import com.compo.mdm.dto.AuditLogResponse;
import com.compo.mdm.entity.AuditLog;
import com.compo.mdm.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Audit Log", description = "API для просмотра истории действий пользователей")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "Получить список записей аудита с фильтрацией")
    public ResponseEntity<Page<AuditLogResponse>> getAuditLogs(
            @RequestParam(required = false) AuditLog.EntityType entityType,
            @RequestParam(required = false) UUID entityId,
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) UUID modelId,
            @RequestParam(required = false) AuditLog.ActionType actionType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        log.debug("GET /api/v1/audit with filters: entityType={}, entityId={}, userId={}, modelId={}, actionType={}",
                entityType, entityId, userId, modelId, actionType);

        Pageable pageable = PageRequest.of(page, size);
        Page<AuditLogResponse> logs = auditLogService.getAuditLogs(
                entityType, entityId, userId, modelId, actionType, startDate, endDate, pageable
        );
        return ResponseEntity.ok(logs);
    }

    @GetMapping("/entity/{entityType}/{entityId}")
    @Operation(summary = "Получить историю изменений конкретной сущности")
    public ResponseEntity<List<AuditLogResponse>> getEntityHistory(
            @PathVariable AuditLog.EntityType entityType,
            @PathVariable UUID entityId
    ) {
        log.debug("GET /api/v1/audit/entity/{}/{}", entityType, entityId);

        List<AuditLogResponse> history = auditLogService.getEntityHistory(entityType, entityId);
        return ResponseEntity.ok(history);
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Получить историю действий пользователя")
    public ResponseEntity<Page<AuditLogResponse>> getUserAuditLogs(
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        log.debug("GET /api/v1/audit/user/{}", userId);

        Pageable pageable = PageRequest.of(page, size);
        Page<AuditLogResponse> logs = auditLogService.getAuditLogs(
                null, null, userId, null, null, null, null, pageable
        );
        return ResponseEntity.ok(logs);
    }

    @GetMapping("/model/{modelId}")
    @Operation(summary = "Получить историю действий для модели")
    public ResponseEntity<Page<AuditLogResponse>> getModelAuditLogs(
            @PathVariable UUID modelId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        log.debug("GET /api/v1/audit/model/{}", modelId);

        Pageable pageable = PageRequest.of(page, size);
        Page<AuditLogResponse> logs = auditLogService.getAuditLogs(
                null, null, null, modelId, null, null, null, pageable
        );
        return ResponseEntity.ok(logs);
    }
}
