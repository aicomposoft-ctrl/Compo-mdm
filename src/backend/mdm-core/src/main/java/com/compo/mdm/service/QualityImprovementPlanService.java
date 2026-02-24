package com.compo.mdm.service;

import com.compo.mdm.dto.CreateImprovementPlanRequest;
import com.compo.mdm.entity.Model;
import com.compo.mdm.entity.QualityImprovementPlan;
import com.compo.mdm.entity.QualityImprovementTask;
import com.compo.mdm.entity.User;
import com.compo.mdm.exception.ResourceNotFoundException;
import com.compo.mdm.exception.ValidationException;
import com.compo.mdm.repository.ModelRepository;
import com.compo.mdm.repository.QualityImprovementPlanRepository;
import com.compo.mdm.repository.QualityImprovementTaskRepository;
import com.compo.mdm.repository.UserRepository;
import com.compo.mdm.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class QualityImprovementPlanService {

    private final QualityImprovementPlanRepository planRepository;
    private final QualityImprovementTaskRepository taskRepository;
    private final ModelRepository modelRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public QualityImprovementPlan createPlan(CreateImprovementPlanRequest request) {
        log.debug("Creating quality improvement plan: {}", request.getName());
        
        // Валидация
        if (request.getModelId() == null) {
            throw new ValidationException("Model ID is required");
        }
        
        if (request.getName() == null || request.getName().trim().isEmpty()) {
            throw new ValidationException("Name is required");
        }
        
        if (request.getTasks() == null || request.getTasks().isEmpty()) {
            throw new ValidationException("At least one task is required");
        }
        
        // Проверка существования модели
        Model model = modelRepository.findById(request.getModelId())
                .orElseThrow(() -> new ResourceNotFoundException("Model not found: " + request.getModelId()));
        
        // Проверка уникальности имени плана
        if (planRepository.findByModelIdAndName(request.getModelId(), request.getName()).isPresent()) {
            throw new ValidationException("Plan with this name already exists for this model");
        }
        
        UUID currentUserId = SecurityUtils.getCurrentUserIdOrThrow();
        User createdBy = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Current user not found: " + currentUserId));
        
        // Создание плана
        QualityImprovementPlan plan = QualityImprovementPlan.builder()
                .id(UUID.randomUUID())
                .model(model)
                .name(request.getName().trim())
                .description(request.getDescription())
                .status(QualityImprovementPlan.Status.DRAFT)
                .createdBy(createdBy)
                .tasks(new ArrayList<>())
                .build();
        
        plan = planRepository.save(plan);
        
        // Создание задач
        List<QualityImprovementTask> tasks = new ArrayList<>();
        for (CreateImprovementPlanRequest.TaskRequest taskRequest : request.getTasks()) {
            User assignedTo = null;
            if (taskRequest.getAssignedTo() != null) {
                assignedTo = userRepository.findById(taskRequest.getAssignedTo())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "User not found: " + taskRequest.getAssignedTo()));
            }
            
            QualityImprovementTask task = QualityImprovementTask.builder()
                    .id(UUID.randomUUID())
                    .plan(plan)
                    .description(taskRequest.getDescription())
                    .status(QualityImprovementTask.Status.PENDING)
                    .assignedTo(assignedTo)
                    .dueDate(taskRequest.getDueDate())
                    .build();
            
            task = taskRepository.save(task);
            tasks.add(task);
        }
        
        plan.setTasks(tasks);
        plan = planRepository.save(plan);
        
        log.info("Quality improvement plan created: {} for model: {}", plan.getId(), request.getModelId());
        
        // Логирование
        Map<String, Object> changes = new HashMap<>();
        changes.put("name", plan.getName());
        changes.put("taskCount", tasks.size());
        
        auditLogService.logAction(
                com.compo.mdm.entity.AuditLog.ActionType.CREATE,
                com.compo.mdm.entity.AuditLog.EntityType.QUALITY_IMPROVEMENT_PLAN,
                plan.getId(),
                "Quality improvement plan created: " + plan.getName(),
                request.getModelId(),
                changes
        );
        
        return plan;
    }
}
