package com.compo.mdm.service;

import com.compo.mdm.dto.ChangeRequestResponse;
import com.compo.mdm.dto.SubmitChangeRequestRequest;
import com.compo.mdm.entity.*;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.*;
import com.compo.mdm.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ChangeRequestService {

    private final ChangeRequestRepository changeRequestRepository;
    private final WorkflowInstanceRepository workflowInstanceRepository;
    private final RecordRepository recordRepository;
    private final WorkflowRepository workflowRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final UserRepository userRepository;
    private final PermissionService permissionService;
    private final RecordService recordService;
    private final WorkflowInstanceService workflowInstanceService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public ChangeRequestResponse submitForApproval(UUID recordId, SubmitChangeRequestRequest request) {
        log.debug("Submitting record {} for approval", recordId);
        
        // Валидация входных данных
        if (request.getChanges() == null || request.getReason() == null || request.getReason().trim().isEmpty()) {
            throw new ValidationException("Record ID, changes, and reason are required");
        }
        
        if (request.getReason().length() > 1000) {
            throw new ValidationException("Reason must not exceed 1000 characters");
        }
        
        // Проверка существования записи
        com.compo.mdm.entity.Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Record not found: " + recordId));
        
        UUID modelId = record.getModel().getId();
        
        // Проверка наличия активного workflow для модели
        Workflow workflow = workflowRepository.findActiveByModelId(modelId)
                .orElseThrow(() -> new ValidationException("No active workflow configured for this model"));
        
        // Проверка наличия активного WorkflowInstance для записи
        if (workflowInstanceRepository.findActiveByRecordId(recordId).isPresent()) {
            throw new ValidationException("Record already has an active approval process");
        }
        
        // TODO: Валидация изменений согласно схеме модели
        // validationResult = validateChanges(record.model, changes);
        
        // Получение текущего пользователя
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        
        // Проверка прав на изменение записи
        boolean hasPermission = permissionService.checkPermission(
                userId, Permission.ResourceType.RECORD, Permission.Action.UPDATE, recordId
        );
        if (!hasPermission) {
            throw new ValidationException("Insufficient permissions to modify this record");
        }
        
        // TODO: Создание версии записи перед изменениями
        // recordVersion = createRecordVersion(record);
        
        // Создание ChangeRequest
        String changesJson;
        try {
            changesJson = objectMapper.writeValueAsString(request.getChanges());
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new ValidationException("Failed to serialize changes: " + e.getMessage());
        }
        
        ChangeRequest changeRequest = ChangeRequest.builder()
                .id(UUID.randomUUID())
                .record(record)
                .changes(changesJson)
                .reason(request.getReason())
                .status(ChangeRequest.Status.PENDING)
                .requestedBy(user)
                .build();
        
        changeRequest = changeRequestRepository.save(changeRequest);
        
        // Получение первого шага workflow (для проверки существования)
        workflowStepRepository.findByWorkflowIdAndStepOrder(
                workflow.getId(), 1
        ).orElseThrow(() -> new ValidationException("First workflow step not found"));
        
        // Создание WorkflowInstance
        WorkflowInstance instance = workflowInstanceService.createInstance(
                workflow.getId(), changeRequest.getId(), recordId
        );
        
        // Обновление статуса ChangeRequest
        changeRequest.setStatus(ChangeRequest.Status.IN_PROGRESS);
        changeRequest = changeRequestRepository.save(changeRequest);
        
        // TODO: Уведомление согласующих первого шага
        // notifyApprovers(instance, firstStep);
        
        // Логирование действия
        Map<String, Object> auditChanges = new HashMap<>();
        auditChanges.put("changes", request.getChanges());
        auditChanges.put("reason", request.getReason());
        
        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.WORKFLOW_INSTANCE,
                instance.getId(),
                "Workflow started for record " + recordId,
                modelId,
                auditChanges
        );
        
        return toResponse(changeRequest, instance.getId());
    }

    public ChangeRequestResponse getChangeRequestById(UUID id) {
        log.debug("Getting change request by id: {}", id);
        
        ChangeRequest changeRequest = changeRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Change request not found: " + id));
        
        UUID workflowInstanceId = null;
        if (changeRequest.getWorkflowInstance() != null) {
            workflowInstanceId = changeRequest.getWorkflowInstance().getId();
        }
        
        return toResponse(changeRequest, workflowInstanceId);
    }
    
    private ChangeRequestResponse toResponse(ChangeRequest changeRequest, UUID workflowInstanceId) {
        Map<String, Object> changes = null;
        try {
            changes = objectMapper.readValue(changeRequest.getChanges(), Map.class);
        } catch (Exception e) {
            log.warn("Failed to parse changes JSON", e);
            changes = new HashMap<>();
        }
        
        return ChangeRequestResponse.builder()
                .id(changeRequest.getId())
                .recordId(changeRequest.getRecord().getId())
                .changes(changes)
                .reason(changeRequest.getReason())
                .status(changeRequest.getStatus())
                .requestedBy(changeRequest.getRequestedBy().getId())
                .requestedByUsername(changeRequest.getRequestedBy().getUsername())
                .createdAt(changeRequest.getCreatedAt())
                .updatedAt(changeRequest.getUpdatedAt())
                .workflowInstanceId(workflowInstanceId)
                .build();
    }
}
