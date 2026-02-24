package com.compo.mdm.service;

import com.compo.mdm.dto.ApprovalRequest;
import com.compo.mdm.dto.ApprovalResponse;
import com.compo.mdm.dto.RejectionRequest;
import com.compo.mdm.dto.UpdateRecordRequest;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class WorkflowInstanceService {

    private final WorkflowInstanceRepository workflowInstanceRepository;
    private final WorkflowApprovalRepository workflowApprovalRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final WorkflowRepository workflowRepository;
    private final ChangeRequestRepository changeRequestRepository;
    private final RecordRepository recordRepository;
    private final UserRoleService userRoleService;
    private final UserRepository userRepository;
    private final RecordService recordService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public WorkflowInstance createInstance(UUID workflowId, UUID changeRequestId, UUID recordId) {
        log.debug("Creating workflow instance for workflow: {}, changeRequest: {}, record: {}", 
                workflowId, changeRequestId, recordId);
        
        Workflow workflow = workflowRepository.findById(workflowId)
                .orElseThrow(() -> new ResourceNotFoundException("Workflow not found: " + workflowId));
        
        ChangeRequest changeRequest = changeRequestRepository.findById(changeRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Change request not found: " + changeRequestId));
        
        com.compo.mdm.entity.Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Record not found: " + recordId));
        
        WorkflowInstance instance = WorkflowInstance.builder()
                .id(UUID.randomUUID())
                .workflow(workflow)
                .changeRequest(changeRequest)
                .record(record)
                .status(WorkflowInstance.Status.PENDING)
                .currentStep(1)
                .startedAt(LocalDateTime.now())
                .build();
        
        instance = workflowInstanceRepository.save(instance);
        
        // Обновляем связь в ChangeRequest
        changeRequest.setWorkflowInstance(instance);
        changeRequestRepository.save(changeRequest);
        
        // Уведомление согласующим первого шага
        try {
            notifyWorkflowApprovers(instance, changeRequest, "pending");
        } catch (Exception e) {
            log.warn("Failed to send notifications to approvers", e);
        }
        
        return instance;
    }

    public ApprovalResponse approveChanges(UUID instanceId, ApprovalRequest request) {
        log.debug("Approving changes for workflow instance: {}", instanceId);
        
        // Валидация
        if (instanceId == null) {
            throw new ValidationException("Instance ID is required");
        }
        
        // Получение WorkflowInstance
        WorkflowInstance instance = workflowInstanceRepository.findById(instanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Workflow instance not found: " + instanceId));
        
        // Проверка статуса
        if (instance.getStatus() != WorkflowInstance.Status.PENDING && 
            instance.getStatus() != WorkflowInstance.Status.IN_PROGRESS) {
            throw new ValidationException("Workflow instance is not in a valid state for approval: " + instance.getStatus());
        }
        
        // Получение текущего шага
        WorkflowStep currentStep = workflowStepRepository.findByWorkflowIdAndStepOrder(
                instance.getWorkflow().getId(), instance.getCurrentStep()
        ).orElseThrow(() -> new ValidationException("Current workflow step not found"));
        
        // Получение текущего пользователя
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        
        // Проверка роли пользователя
        List<Role> userRoles = userRoleService.getUserRoles(userId);
        boolean hasRequiredRole = userRoles.stream()
                .anyMatch(role -> role.getId().equals(currentStep.getRole().getId()));
        
        if (!hasRequiredRole) {
            throw new ValidationException("User does not have the required role for this step");
        }
        
        // Создание WorkflowApproval
        WorkflowApproval approval = WorkflowApproval.builder()
                .id(UUID.randomUUID())
                .instance(instance)
                .step(currentStep)
                .approver(user)
                .status(WorkflowApproval.Status.APPROVED)
                .comment(request.getComment())
                .approvedAt(LocalDateTime.now())
                .build();
        
        approval = workflowApprovalRepository.save(approval);
        
        // Проверка, является ли это последним шагом
        long totalSteps = workflowStepRepository.countByWorkflowId(instance.getWorkflow().getId());
        boolean isLastStep = (instance.getCurrentStep() == totalSteps);
        
        if (isLastStep) {
            // Завершение workflow и применение изменений
            instance.setStatus(WorkflowInstance.Status.APPROVED);
            instance.setCompletedAt(LocalDateTime.now());
            workflowInstanceRepository.save(instance);
            
            ChangeRequest changeRequest = instance.getChangeRequest();
            changeRequest.setStatus(ChangeRequest.Status.APPROVED);
            changeRequestRepository.save(changeRequest);
            
            // Применение изменений к записи
            try {
                Map<String, Object> changes = objectMapper.readValue(changeRequest.getChanges(), Map.class);
                
                // Получаем текущие данные записи
                com.compo.mdm.entity.Record record = instance.getRecord();
                Map<String, Object> currentData = objectMapper.readValue(record.getData(), Map.class);
                
                // Объединяем текущие данные с изменениями
                Map<String, Object> updatedData = new HashMap<>(currentData);
                updatedData.putAll(changes);
                
                // Применяем изменения через RecordService
                UpdateRecordRequest updateRequest = UpdateRecordRequest.builder()
                        .data(updatedData)
                        .build();
                
                recordService.updateRecord(
                        record.getModel().getId(),
                        record.getId(),
                        updateRequest,
                        userId
                );
            } catch (Exception e) {
                log.error("Failed to apply changes to record", e);
                throw new ValidationException("Failed to apply changes: " + e.getMessage());
            }
            
            // Логирование
            auditLogService.logAction(
                    AuditLog.ActionType.APPROVE,
                    AuditLog.EntityType.WORKFLOW_INSTANCE,
                    instanceId,
                    "Workflow approved and changes applied",
                    instance.getRecord().getModel().getId(),
                    null
            );
        } else {
            // Переход к следующему шагу
            int nextStep = instance.getCurrentStep() + 1;
            instance.setCurrentStep(nextStep);
            instance.setStatus(WorkflowInstance.Status.IN_PROGRESS);
            workflowInstanceRepository.save(instance);
            
            // Получение changeRequest для уведомлений
            ChangeRequest changeRequestForNotification = instance.getChangeRequest();
            
            // Уведомление согласующим следующего шага
            try {
                notifyWorkflowApprovers(instance, changeRequestForNotification, "pending");
            } catch (Exception e) {
                log.warn("Failed to send notifications to approvers", e);
            }
            
            // Логирование
            auditLogService.logAction(
                    AuditLog.ActionType.APPROVE,
                    AuditLog.EntityType.WORKFLOW_APPROVAL,
                    approval.getId(),
                    "Step " + instance.getCurrentStep() + " approved, moving to step " + nextStep,
                    instance.getRecord().getModel().getId(),
                    null
            );
        }
        
        return toApprovalResponse(approval, instance);
    }

    public ApprovalResponse rejectChanges(UUID instanceId, RejectionRequest request) {
        log.debug("Rejecting changes for workflow instance: {}", instanceId);
        
        // Валидация
        if (instanceId == null) {
            throw new ValidationException("Instance ID is required");
        }
        
        if (request.getComment() == null || request.getComment().trim().isEmpty()) {
            throw new ValidationException("Comment is required for rejection");
        }
        
        if (request.getComment().length() > 1000) {
            throw new ValidationException("Comment must not exceed 1000 characters");
        }
        
        // Получение WorkflowInstance
        WorkflowInstance instance = workflowInstanceRepository.findById(instanceId)
                .orElseThrow(() -> new ResourceNotFoundException("Workflow instance not found: " + instanceId));
        
        // Проверка статуса
        if (instance.getStatus() != WorkflowInstance.Status.PENDING && 
            instance.getStatus() != WorkflowInstance.Status.IN_PROGRESS) {
            throw new ValidationException("Workflow instance is not in a valid state for rejection: " + instance.getStatus());
        }
        
        // Получение текущего шага
        WorkflowStep currentStep = workflowStepRepository.findByWorkflowIdAndStepOrder(
                instance.getWorkflow().getId(), instance.getCurrentStep()
        ).orElseThrow(() -> new ValidationException("Current workflow step not found"));
        
        // Получение текущего пользователя
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        
        // Проверка роли пользователя
        List<Role> userRoles = userRoleService.getUserRoles(userId);
        boolean hasRequiredRole = userRoles.stream()
                .anyMatch(role -> role.getId().equals(currentStep.getRole().getId()));
        
        if (!hasRequiredRole) {
            throw new ValidationException("User does not have the required role for this step");
        }
        
        // Создание WorkflowApproval с отклонением
        WorkflowApproval approval = WorkflowApproval.builder()
                .id(UUID.randomUUID())
                .instance(instance)
                .step(currentStep)
                .approver(user)
                .status(WorkflowApproval.Status.REJECTED)
                .comment(request.getComment())
                .approvedAt(LocalDateTime.now())
                .build();
        
        approval = workflowApprovalRepository.save(approval);
        
        // Завершение workflow с отклонением
        instance.setStatus(WorkflowInstance.Status.REJECTED);
        instance.setCompletedAt(LocalDateTime.now());
        workflowInstanceRepository.save(instance);
        
        // Обновление статуса ChangeRequest
        ChangeRequest changeRequest = instance.getChangeRequest();
        changeRequest.setStatus(ChangeRequest.Status.REJECTED);
        changeRequestRepository.save(changeRequest);
        
        // Уведомление инициатору об отклонении
        try {
            String recordName = extractRecordName(instance.getRecord());
            notificationService.createNotification(
                    changeRequest.getRequestedBy().getId(),
                    Notification.Type.WORKFLOW_REJECTED,
                    "Changes rejected for " + recordName,
                    "Your change request has been rejected. Reason: " + request.getComment(),
                    Map.of(
                            "workflowInstanceId", instance.getId().toString(),
                            "recordId", instance.getRecord().getId().toString(),
                            "changeRequestId", changeRequest.getId().toString(),
                            "rejectionComment", request.getComment()
                    )
            );
        } catch (Exception e) {
            log.warn("Failed to send notification about rejection", e);
        }
        
        // Логирование
        auditLogService.logAction(
                AuditLog.ActionType.REJECT,
                AuditLog.EntityType.WORKFLOW_INSTANCE,
                instanceId,
                "Workflow rejected: " + request.getComment(),
                instance.getRecord().getModel().getId(),
                null
        );
        
        return toApprovalResponse(approval, instance);
    }
    
    private void notifyWorkflowApprovers(WorkflowInstance instance, ChangeRequest changeRequest, String action) {
        // Получение текущего шага
        WorkflowStep currentStep = workflowStepRepository.findByWorkflowIdAndStepOrder(
                instance.getWorkflow().getId(), instance.getCurrentStep()
        ).orElse(null);
        
        if (currentStep == null) {
            log.warn("Current step not found for workflow instance: {}", instance.getId());
            return;
        }
        
        // Получение пользователей с требуемой ролью
        List<Role> roles = List.of(currentStep.getRole());
        List<User> usersWithRole = userRoleService.getUsersByRoles(roles);
        
        if (usersWithRole.isEmpty()) {
            log.warn("No users found with role: {}", currentStep.getRole().getId());
            return;
        }
        
        // Получение записи и инициатора
        com.compo.mdm.entity.Record record = instance.getRecord();
        User requester = changeRequest.getRequestedBy();
        String recordName = extractRecordName(record);
        
        // Построение сообщения
        String message = buildNotificationMessage(instance, record, changeRequest, requester, action);
        String title = getNotificationTitleForAction(action, recordName);
        Notification.Type type = getNotificationTypeForAction(action);
        
        // Создание уведомлений для каждого согласующего
        for (User user : usersWithRole) {
            // Пропускаем инициатора, если он имеет нужную роль
            if (user.getId().equals(changeRequest.getRequestedBy().getId())) {
                continue;
            }
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("workflowInstanceId", instance.getId().toString());
            metadata.put("recordId", instance.getRecord().getId().toString());
            metadata.put("changeRequestId", changeRequest.getId().toString());
            metadata.put("stepOrder", currentStep.getStepOrder());
            metadata.put("action", action);
            
            notificationService.createNotification(
                    user.getId(),
                    type,
                    title,
                    message,
                    metadata
            );
        }
    }
    
    private Notification.Type getNotificationTypeForAction(String action) {
        return switch (action) {
            case "pending" -> Notification.Type.WORKFLOW_APPROVAL_REQUIRED;
            case "approved" -> Notification.Type.WORKFLOW_APPROVED;
            case "rejected" -> Notification.Type.WORKFLOW_REJECTED;
            default -> Notification.Type.WORKFLOW_APPROVAL_REQUIRED;
        };
    }
    
    private String getNotificationTitleForAction(String action, String recordName) {
        return switch (action) {
            case "pending" -> "Approval required for " + recordName;
            case "approved" -> "Changes approved for " + recordName;
            case "rejected" -> "Changes rejected for " + recordName;
            default -> "Workflow update for " + recordName;
        };
    }
    
    private String buildNotificationMessage(WorkflowInstance instance, com.compo.mdm.entity.Record record, 
                                           ChangeRequest changeRequest, User requester, String action) {
        String recordName = extractRecordName(record);
        
        return switch (action) {
            case "pending" -> String.format(
                    "User %s requested approval for changes to record %s. Reason: %s",
                    requester.getUsername(), recordName, changeRequest.getReason());
            case "approved" -> "Changes to record " + recordName + " have been approved and applied.";
            case "rejected" -> "Changes to record " + recordName + " have been rejected.";
            case "cancelled" -> String.format(
                    "Change request for record %s has been cancelled by %s",
                    recordName, requester.getUsername());
            default -> "Workflow update for record " + recordName;
        };
    }
    
    private String extractRecordName(com.compo.mdm.entity.Record record) {
        try {
            Map<String, Object> data = objectMapper.readValue(record.getData(), Map.class);
            if (data.containsKey("name")) {
                return data.get("name").toString();
            }
        } catch (Exception e) {
            log.debug("Failed to extract record name", e);
        }
        return "Record " + record.getId().toString().substring(0, 8);
    }
    
    private ApprovalResponse toApprovalResponse(WorkflowApproval approval, WorkflowInstance instance) {
        return ApprovalResponse.builder()
                .id(approval.getId())
                .instanceId(approval.getInstance().getId())
                .stepId(approval.getStep().getId())
                .stepOrder(approval.getStep().getStepOrder())
                .approverId(approval.getApprover().getId())
                .approverUsername(approval.getApprover().getUsername())
                .status(approval.getStatus())
                .comment(approval.getComment())
                .approvedAt(approval.getApprovedAt())
                .workflowInstanceId(instance.getId())
                .workflowStatus(convertStatus(instance.getStatus()))
                .currentStep(instance.getCurrentStep())
                .build();
    }
    
    private ApprovalResponse.WorkflowInstanceStatus convertStatus(WorkflowInstance.Status status) {
        return switch (status) {
            case PENDING -> ApprovalResponse.WorkflowInstanceStatus.PENDING;
            case IN_PROGRESS -> ApprovalResponse.WorkflowInstanceStatus.IN_PROGRESS;
            case APPROVED -> ApprovalResponse.WorkflowInstanceStatus.APPROVED;
            case REJECTED -> ApprovalResponse.WorkflowInstanceStatus.REJECTED;
            case CANCELLED -> ApprovalResponse.WorkflowInstanceStatus.CANCELLED;
        };
    }
}
