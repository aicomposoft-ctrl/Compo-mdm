package com.compo.mdm.service;

import com.compo.mdm.dto.CreateWorkflowRequest;
import com.compo.mdm.dto.WorkflowResponse;
import com.compo.mdm.entity.*;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.repository.RoleRepository;
import com.compo.mdm.repository.UserRepository;
import com.compo.mdm.repository.WorkflowRepository;
import com.compo.mdm.repository.WorkflowStepRepository;
import com.compo.mdm.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class WorkflowService {

    private final WorkflowRepository workflowRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final ModelRepository modelRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public WorkflowResponse createWorkflow(UUID modelId, CreateWorkflowRequest request) {
        log.debug("Creating workflow: {} for model: {}", request.getName(), modelId);
        
        // Валидация входных данных
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ValidationException("Name is required");
        }
        
        if (request.getName().length() < 3 || request.getName().length() > 255) {
            throw new ValidationException("Name must be between 3 and 255 characters");
        }
        
        // Проверка существования модели
        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResourceNotFoundException("Model not found: " + modelId));
        
        // Проверка уникальности названия для модели
        if (workflowRepository.findByModelIdAndName(modelId, request.getName()).isPresent()) {
            throw new ValidationException("Workflow with name '" + request.getName() + "' already exists for this model");
        }
        
        // Валидация шагов
        if (request.getSteps() == null || request.getSteps().isEmpty()) {
            throw new ValidationException("At least one step is required");
        }
        
        // Проверка последовательности шагов
        List<Integer> stepOrders = request.getSteps().stream()
                .map(CreateWorkflowRequest.WorkflowStepRequest::getOrder)
                .sorted()
                .collect(Collectors.toList());
        
        for (int i = 0; i < stepOrders.size(); i++) {
            if (stepOrders.get(i) != i + 1) {
                throw new ValidationException("Step orders must be sequential (1, 2, 3...)");
            }
        }
        
        // Валидация каждого шага
        for (CreateWorkflowRequest.WorkflowStepRequest stepRequest : request.getSteps()) {
            // Проверка существования роли
            Role role = roleRepository.findById(stepRequest.getRoleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + stepRequest.getRoleId()));
            
            // Проверка типа действия
            if (stepRequest.getActionType() == null) {
                throw new ValidationException("Action type is required for step " + stepRequest.getOrder());
            }
        }
        
        // Получение текущего пользователя
        UUID userId = SecurityUtils.getCurrentUserIdOrThrow();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        
        // Создание workflow
        Workflow workflow = Workflow.builder()
                .id(UUID.randomUUID())
                .name(request.getName())
                .model(model)
                .description(request.getDescription())
                .status(Workflow.Status.INACTIVE)
                .createdBy(user)
                .build();
        
        workflow = workflowRepository.save(workflow);
        
        // Создание шагов
        List<WorkflowStep> steps = new ArrayList<>();
        for (CreateWorkflowRequest.WorkflowStepRequest stepRequest : request.getSteps()) {
            Role role = roleRepository.findById(stepRequest.getRoleId()).orElseThrow();
            
            WorkflowStep step = WorkflowStep.builder()
                    .id(UUID.randomUUID())
                    .workflow(workflow)
                    .stepOrder(stepRequest.getOrder())
                    .role(role)
                    .actionType(stepRequest.getActionType())
                    .isRequired(stepRequest.getIsRequired() != null ? stepRequest.getIsRequired() : true)
                    .canDelegate(stepRequest.getCanDelegate() != null ? stepRequest.getCanDelegate() : false)
                    .build();
            
            step = workflowStepRepository.save(step);
            steps.add(step);
        }
        
        // Логирование действия
        Map<String, Object> changes = new HashMap<>();
        changes.put("name", request.getName());
        changes.put("modelId", modelId);
        changes.put("stepsCount", steps.size());
        
        auditLogService.logAction(
                AuditLog.ActionType.CREATE,
                AuditLog.EntityType.WORKFLOW,
                workflow.getId(),
                request.getName(),
                modelId,
                changes
        );
        
        return toResponse(workflow);
    }

    public WorkflowResponse getWorkflowById(UUID id) {
        log.debug("Getting workflow by id: {}", id);
        
        Workflow workflow = workflowRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Workflow not found: " + id));
        
        return toResponse(workflow);
    }

    public List<WorkflowResponse> getWorkflowsByModelId(UUID modelId) {
        log.debug("Getting workflows for model: {}", modelId);
        
        List<Workflow> workflows = workflowRepository.findByModelId(modelId);
        return workflows.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public WorkflowResponse activateWorkflow(UUID id) {
        log.debug("Activating workflow: {}", id);
        
        Workflow workflow = workflowRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Workflow not found: " + id));
        
        // Проверка наличия активных экземпляров (будет реализовано позже)
        // List<WorkflowInstance> activeInstances = workflowInstanceRepository.findActiveByWorkflowId(id);
        // if (!activeInstances.isEmpty()) {
        //     throw new ValidationException("Cannot modify workflow with active instances");
        // }
        
        workflow.setStatus(Workflow.Status.ACTIVE);
        workflow = workflowRepository.save(workflow);
        
        // Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("status", "ACTIVE");
        
        auditLogService.logAction(
                AuditLog.ActionType.UPDATE,
                AuditLog.EntityType.WORKFLOW,
                workflow.getId(),
                workflow.getName(),
                workflow.getModel().getId(),
                changes
        );
        
        return toResponse(workflow);
    }

    public WorkflowResponse deactivateWorkflow(UUID id) {
        log.debug("Deactivating workflow: {}", id);
        
        Workflow workflow = workflowRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Workflow not found: " + id));
        
        workflow.setStatus(Workflow.Status.INACTIVE);
        workflow = workflowRepository.save(workflow);
        
        // Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("status", "INACTIVE");
        
        auditLogService.logAction(
                AuditLog.ActionType.UPDATE,
                AuditLog.EntityType.WORKFLOW,
                workflow.getId(),
                workflow.getName(),
                workflow.getModel().getId(),
                changes
        );
        
        return toResponse(workflow);
    }
    
    private WorkflowResponse toResponse(Workflow workflow) {
        List<WorkflowStep> steps = workflowStepRepository.findByWorkflowIdOrderByStepOrder(workflow.getId());
        
        List<WorkflowResponse.WorkflowStepResponse> stepResponses = steps.stream()
                .map(step -> WorkflowResponse.WorkflowStepResponse.builder()
                        .id(step.getId())
                        .stepOrder(step.getStepOrder())
                        .roleId(step.getRole().getId())
                        .roleName(step.getRole().getName())
                        .actionType(step.getActionType())
                        .isRequired(step.getIsRequired())
                        .canDelegate(step.getCanDelegate())
                        .build())
                .collect(Collectors.toList());
        
        return WorkflowResponse.builder()
                .id(workflow.getId())
                .name(workflow.getName())
                .modelId(workflow.getModel().getId())
                .modelName(workflow.getModel().getName())
                .description(workflow.getDescription())
                .status(workflow.getStatus())
                .createdBy(workflow.getCreatedBy() != null ? workflow.getCreatedBy().getId() : null)
                .createdByUsername(workflow.getCreatedBy() != null ? workflow.getCreatedBy().getUsername() : null)
                .createdAt(workflow.getCreatedAt())
                .updatedAt(workflow.getUpdatedAt())
                .steps(stepResponses)
                .build();
    }
}
