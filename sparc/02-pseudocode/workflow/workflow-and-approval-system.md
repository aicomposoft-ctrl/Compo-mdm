# Псевдокод: Workflow и процессы утверждения

**Дата создания:** 2026-02-03  
**Статус:** В разработке  
**Связанная спецификация:** `sparc/01-specification/workflow/workflow-and-approval-system.md`

---

## Алгоритм 1: Создание Workflow

```
FUNCTION createWorkflow(modelId, name, description, steps):
    // Валидация входных данных
    IF modelId IS NULL OR name IS EMPTY:
        RETURN ERROR(400, "Model ID and name are required")
    
    IF name.length < 3 OR name.length > 255:
        RETURN ERROR(400, "Name must be between 3 and 255 characters")
    
    // Проверка существования модели
    model = modelRepository.findById(modelId)
    IF model IS NULL:
        RETURN ERROR(404, "Model not found")
    
    // Проверка уникальности названия для модели
    existingWorkflow = workflowRepository.findByModelIdAndName(modelId, name)
    IF existingWorkflow IS NOT NULL:
        RETURN ERROR(409, "Workflow with this name already exists for this model")
    
    // Валидация шагов
    IF steps IS EMPTY:
        RETURN ERROR(400, "At least one step is required")
    
    // Проверка последовательности шагов
    stepOrders = steps.map(step => step.order).sort()
    FOR i = 0 TO stepOrders.length - 1:
        IF stepOrders[i] != i + 1:
            RETURN ERROR(400, "Step orders must be sequential (1, 2, 3...)")
    
    // Валидация каждого шага
    FOR EACH step IN steps:
        // Проверка существования роли
        role = roleRepository.findById(step.roleId)
        IF role IS NULL:
            RETURN ERROR(404, "Role not found: " + step.roleId)
        
        // Проверка типа действия
        IF step.actionType NOT IN [CREATE, UPDATE, DELETE, ANY]:
            RETURN ERROR(400, "Invalid action type: " + step.actionType)
    
    // Получение текущего пользователя
    userId = SecurityUtils.getCurrentUserId()
    
    // Создание workflow
    workflow = Workflow.builder()
        .id = generateUUID()
        .name = name
        .modelId = modelId
        .description = description
        .status = INACTIVE
        .createdBy = userId
        .createdAt = currentTimestamp()
        .updatedAt = currentTimestamp()
        .build()
    
    workflow = workflowRepository.save(workflow)
    
    // Создание шагов
    FOR EACH step IN steps:
        workflowStep = WorkflowStep.builder()
            .id = generateUUID()
            .workflowId = workflow.id
            .stepOrder = step.order
            .roleId = step.roleId
            .actionType = step.actionType
            .isRequired = step.isRequired ?? TRUE
            .canDelegate = step.canDelegate ?? FALSE
            .createdAt = currentTimestamp()
            .build()
        
        workflowStepRepository.save(workflowStep)
    
    // Логирование действия
    auditLogService.logAction(
        CREATE, WORKFLOW, workflow.id, name, modelId, changes
    )
    
    RETURN workflowResponse(workflow)
END FUNCTION
```

---

## Алгоритм 2: Отправка записи на утверждение

```
FUNCTION submitForApproval(recordId, changes, reason):
    // Валидация входных данных
    IF recordId IS NULL OR changes IS NULL OR reason IS EMPTY:
        RETURN ERROR(400, "Record ID, changes, and reason are required")
    
    IF reason.length > 1000:
        RETURN ERROR(400, "Reason must not exceed 1000 characters")
    
    // Проверка существования записи
    record = recordRepository.findById(recordId)
    IF record IS NULL:
        RETURN ERROR(404, "Record not found")
    
    modelId = record.modelId
    
    // Проверка наличия активного workflow для модели
    workflow = workflowRepository.findActiveByModelId(modelId)
    IF workflow IS NULL:
        RETURN ERROR(400, "No active workflow configured for this model")
    
    // Проверка наличия активного WorkflowInstance для записи
    activeInstance = workflowInstanceRepository.findActiveByRecordId(recordId)
    IF activeInstance IS NOT NULL:
        RETURN ERROR(409, "Record already has an active approval process")
    
    // Валидация изменений согласно схеме модели
    validationResult = validateChanges(record.model, changes)
    IF validationResult.isValid == FALSE:
        RETURN ERROR(400, "Invalid changes: " + validationResult.errors)
    
    // Получение текущего пользователя
    userId = SecurityUtils.getCurrentUserId()
    
    // Проверка прав на изменение записи
    hasPermission = permissionService.checkPermission(
        userId, RECORD, UPDATE, recordId
    )
    IF hasPermission == FALSE:
        RETURN ERROR(403, "Insufficient permissions to modify this record")
    
    // Создание версии записи перед изменениями
    recordVersion = createRecordVersion(record)
    
    // Создание ChangeRequest
    changeRequest = ChangeRequest.builder()
        .id = generateUUID()
        .recordId = recordId
        .changes = serializeToJson(changes)
        .reason = reason
        .status = PENDING
        .requestedBy = userId
        .createdAt = currentTimestamp()
        .updatedAt = currentTimestamp()
        .build()
    
    changeRequest = changeRequestRepository.save(changeRequest)
    
    // Получение первого шага workflow
    firstStep = workflowStepRepository.findByWorkflowIdAndOrder(
        workflow.id, 1
    )
    
    // Создание WorkflowInstance
    workflowInstance = WorkflowInstance.builder()
        .id = generateUUID()
        .workflowId = workflow.id
        .changeRequestId = changeRequest.id
        .recordId = recordId
        .status = PENDING
        .currentStep = 1
        .startedAt = currentTimestamp()
        .createdAt = currentTimestamp()
        .updatedAt = currentTimestamp()
        .build()
    
    workflowInstance = workflowInstanceRepository.save(workflowInstance)
    
    // Обновление статуса ChangeRequest
    changeRequest.status = IN_PROGRESS
    changeRequestRepository.save(changeRequest)
    
    // Уведомление согласующих первого шага
    notifyApprovers(workflowInstance, firstStep)
    
    // Логирование действия
    auditLogService.logAction(
        CREATE, WORKFLOW_INSTANCE, workflowInstance.id, 
        "Workflow started for record " + recordId, modelId, changes
    )
    
    RETURN workflowInstanceResponse(workflowInstance)
END FUNCTION
```

---

## Алгоритм 3: Утверждение изменений

```
FUNCTION approveChanges(instanceId, comment):
    // Валидация входных данных
    IF instanceId IS NULL:
        RETURN ERROR(400, "Instance ID is required")
    
    IF comment.length > 1000:
        RETURN ERROR(400, "Comment must not exceed 1000 characters")
    
    // Получение WorkflowInstance
    instance = workflowInstanceRepository.findById(instanceId)
    IF instance IS NULL:
        RETURN ERROR(404, "Workflow instance not found")
    
    // Проверка статуса
    IF instance.status NOT IN [PENDING, IN_PROGRESS]:
        RETURN ERROR(400, "Workflow instance is not in a valid state for approval")
    
    // Получение текущего шага
    currentStep = workflowStepRepository.findByWorkflowIdAndOrder(
        instance.workflowId, instance.currentStep
    )
    IF currentStep IS NULL:
        RETURN ERROR(500, "Current workflow step not found")
    
    // Получение текущего пользователя
    userId = SecurityUtils.getCurrentUserId()
    
    // Проверка роли пользователя
    userRoles = userRoleService.getUserRoles(userId)
    hasRequiredRole = FALSE
    FOR EACH role IN userRoles:
        IF role.id == currentStep.roleId:
            hasRequiredRole = TRUE
            BREAK
    
    IF hasRequiredRole == FALSE:
        RETURN ERROR(403, "User does not have the required role for this step")
    
    // Проверка, что пользователь не является инициатором (опционально)
    changeRequest = changeRequestRepository.findById(instance.changeRequestId)
    IF changeRequest.requestedBy == userId:
        // Можно разрешить или запретить - зависит от бизнес-логики
        // RETURN ERROR(400, "Cannot approve your own change request")
    END IF
    
    // Создание WorkflowApproval
    approval = WorkflowApproval.builder()
        .id = generateUUID()
        .instanceId = instanceId
        .stepId = currentStep.id
        .approverId = userId
        .status = APPROVED
        .comment = comment
        .approvedAt = currentTimestamp()
        .createdAt = currentTimestamp()
        .build()
    
    approval = workflowApprovalRepository.save(approval)
    
    // Проверка, является ли это последним шагом
    totalSteps = workflowStepRepository.countByWorkflowId(instance.workflowId)
    isLastStep = (instance.currentStep == totalSteps)
    
    IF isLastStep:
        // Завершение workflow и применение изменений
        instance.status = APPROVED
        instance.completedAt = currentTimestamp()
        workflowInstanceRepository.save(instance)
        
        changeRequest.status = APPROVED
        changeRequestRepository.save(changeRequest)
        
        // Применение изменений к записи
        record = recordRepository.findById(instance.recordId)
        applyChanges(record, changeRequest.changes)
        recordRepository.save(record)
        
        // Уведомление инициатора об утверждении
        notifyRequester(changeRequest, "approved")
        
        // Логирование
        auditLogService.logAction(
            APPROVE, WORKFLOW_INSTANCE, instanceId,
            "Workflow approved and changes applied", record.modelId, null
        )
    ELSE:
        // Переход к следующему шагу
        nextStep = instance.currentStep + 1
        instance.currentStep = nextStep
        instance.status = IN_PROGRESS
        instance.updatedAt = currentTimestamp()
        workflowInstanceRepository.save(instance)
        
        // Получение следующего шага
        nextStepEntity = workflowStepRepository.findByWorkflowIdAndOrder(
            instance.workflowId, nextStep
        )
        
        // Уведомление согласующих следующего шага
        notifyApprovers(instance, nextStepEntity)
        
        // Логирование
        auditLogService.logAction(
            APPROVE, WORKFLOW_APPROVAL, approval.id,
            "Step " + instance.currentStep + " approved, moving to step " + nextStep,
            record.modelId, null
        )
    END IF
    
    RETURN approvalResponse(approval)
END FUNCTION
```

---

## Алгоритм 4: Отклонение изменений

```
FUNCTION rejectChanges(instanceId, comment):
    // Валидация входных данных
    IF instanceId IS NULL:
        RETURN ERROR(400, "Instance ID is required")
    
    IF comment IS EMPTY:
        RETURN ERROR(400, "Comment is required for rejection")
    
    IF comment.length > 1000:
        RETURN ERROR(400, "Comment must not exceed 1000 characters")
    
    // Получение WorkflowInstance
    instance = workflowInstanceRepository.findById(instanceId)
    IF instance IS NULL:
        RETURN ERROR(404, "Workflow instance not found")
    
    // Проверка статуса
    IF instance.status NOT IN [PENDING, IN_PROGRESS]:
        RETURN ERROR(400, "Workflow instance is not in a valid state for rejection")
    
    // Получение текущего шага
    currentStep = workflowStepRepository.findByWorkflowIdAndOrder(
        instance.workflowId, instance.currentStep
    )
    
    // Получение текущего пользователя
    userId = SecurityUtils.getCurrentUserId()
    
    // Проверка роли пользователя
    userRoles = userRoleService.getUserRoles(userId)
    hasRequiredRole = FALSE
    FOR EACH role IN userRoles:
        IF role.id == currentStep.roleId:
            hasRequiredRole = TRUE
            BREAK
    
    IF hasRequiredRole == FALSE:
        RETURN ERROR(403, "User does not have the required role for this step")
    
    // Создание WorkflowApproval с отклонением
    approval = WorkflowApproval.builder()
        .id = generateUUID()
        .instanceId = instanceId
        .stepId = currentStep.id
        .approverId = userId
        .status = REJECTED
        .comment = comment
        .approvedAt = currentTimestamp()
        .createdAt = currentTimestamp()
        .build()
    
    approval = workflowApprovalRepository.save(approval)
    
    // Завершение workflow с отклонением
    instance.status = REJECTED
    instance.completedAt = currentTimestamp()
    instance.updatedAt = currentTimestamp()
    workflowInstanceRepository.save(instance)
    
    // Обновление статуса ChangeRequest
    changeRequest = changeRequestRepository.findById(instance.changeRequestId)
    changeRequest.status = REJECTED
    changeRequest.updatedAt = currentTimestamp()
    changeRequestRepository.save(changeRequest)
    
    // Откат изменений (если они были применены частично)
    // В данном случае изменения еще не применены, так как workflow не завершен
    // Но можно добавить логику отката, если нужно
    
    // Уведомление инициатора об отклонении
    notifyRequester(changeRequest, "rejected", comment)
    
    // Логирование
    record = recordRepository.findById(instance.recordId)
    auditLogService.logAction(
        REJECT, WORKFLOW_INSTANCE, instanceId,
        "Workflow rejected: " + comment, record.modelId, null
    )
    
    RETURN approvalResponse(approval)
END FUNCTION
```

---

## Алгоритм 5: Получение списка ожидающих утверждения

```
FUNCTION getPendingApprovals(filters, pageable):
    // Получение текущего пользователя
    userId = SecurityUtils.getCurrentUserId()
    
    // Получение ролей пользователя
    userRoles = userRoleService.getUserRoles(userId)
    roleIds = userRoles.map(role => role.id)
    
    IF roleIds IS EMPTY:
        RETURN emptyPage()
    
    // Построение запроса
    query = SELECT wi.* FROM workflow_instances wi
        JOIN workflow_steps ws ON wi.workflow_id = ws.workflow_id
        WHERE wi.status IN [PENDING, IN_PROGRESS]
        AND ws.step_order = wi.current_step
        AND ws.role_id IN roleIds
    
    // Применение фильтров
    IF filters.status IS NOT NULL:
        query = query + " AND wi.status = " + filters.status
    
    IF filters.modelId IS NOT NULL:
        query = query + " AND wi.record_id IN (SELECT id FROM records WHERE model_id = " + filters.modelId + ")"
    
    IF filters.startDate IS NOT NULL:
        query = query + " AND wi.started_at >= " + filters.startDate
    
    IF filters.endDate IS NOT NULL:
        query = query + " AND wi.started_at <= " + filters.endDate
    
    // Сортировка
    query = query + " ORDER BY wi.started_at DESC"
    
    // Применение пагинации
    query = query + " LIMIT " + pageable.size + " OFFSET " + (pageable.page * pageable.size)
    
    // Выполнение запроса
    instances = executeQuery(query)
    
    // Преобразование в ответы
    responses = []
    FOR EACH instance IN instances:
        changeRequest = changeRequestRepository.findById(instance.changeRequestId)
        record = recordRepository.findById(instance.recordId)
        workflow = workflowRepository.findById(instance.workflowId)
        
        response = WorkflowInstanceResponse.builder()
            .id = instance.id
            .workflowName = workflow.name
            .recordId = record.id
            .recordName = record.name // или другой идентификатор
            .status = instance.status
            .currentStep = instance.currentStep
            .requestedBy = changeRequest.requestedBy
            .requestedAt = changeRequest.createdAt
            .startedAt = instance.startedAt
            .changes = deserializeJson(changeRequest.changes)
            .reason = changeRequest.reason
            .build()
        
        responses.add(response)
    
    RETURN page(responses, totalCount, pageable)
END FUNCTION
```

---

## Алгоритм 6: Получение статуса утверждения

```
FUNCTION getApprovalStatus(recordId):
    // Валидация
    IF recordId IS NULL:
        RETURN ERROR(400, "Record ID is required")
    
    // Проверка существования записи
    record = recordRepository.findById(recordId)
    IF record IS NULL:
        RETURN ERROR(404, "Record not found")
    
    // Получение текущего пользователя
    userId = SecurityUtils.getCurrentUserId()
    
    // Проверка прав доступа
    hasPermission = permissionService.checkPermission(
        userId, RECORD, READ, recordId
    )
    IF hasPermission == FALSE:
        RETURN ERROR(403, "Insufficient permissions")
    
    // Получение активного WorkflowInstance
    activeInstance = workflowInstanceRepository.findActiveByRecordId(recordId)
    
    IF activeInstance IS NULL:
        // Получение последнего завершенного WorkflowInstance
        lastInstance = workflowInstanceRepository.findLastCompletedByRecordId(recordId)
        
        IF lastInstance IS NULL:
            RETURN {
                hasActiveWorkflow: FALSE,
                status: null,
                message: "No approval process for this record"
            }
        ELSE:
            RETURN buildStatusResponse(lastInstance, FALSE)
        END IF
    ELSE:
        RETURN buildStatusResponse(activeInstance, TRUE)
    END IF
END FUNCTION

FUNCTION buildStatusResponse(instance, isActive):
    workflow = workflowRepository.findById(instance.workflowId)
    changeRequest = changeRequestRepository.findById(instance.changeRequestId)
    
    // Получение всех шагов
    steps = workflowStepRepository.findByWorkflowIdOrderByOrder(instance.workflowId)
    
    // Получение всех утверждений
    approvals = workflowApprovalRepository.findByInstanceId(instance.id)
    
    // Построение информации о шагах
    stepStatuses = []
    FOR EACH step IN steps:
        stepApproval = approvals.find(approval => approval.stepId == step.id)
        
        stepStatus = {
            stepOrder: step.order,
            roleId: step.roleId,
            roleName: getRoleName(step.roleId),
            status: stepApproval != null ? stepApproval.status : PENDING,
            approverId: stepApproval != null ? stepApproval.approverId : null,
            approverName: stepApproval != null ? getUserName(stepApproval.approverId) : null,
            comment: stepApproval != null ? stepApproval.comment : null,
            approvedAt: stepApproval != null ? stepApproval.approvedAt : null,
            isCurrent: (step.order == instance.currentStep)
        }
        
        stepStatuses.add(stepStatus)
    
    RETURN {
        instanceId: instance.id,
        workflowId: instance.workflowId,
        workflowName: workflow.name,
        recordId: instance.recordId,
        status: instance.status,
        isActive: isActive,
        currentStep: instance.currentStep,
        totalSteps: steps.length,
        steps: stepStatuses,
        changeRequest: {
            id: changeRequest.id,
            reason: changeRequest.reason,
            changes: deserializeJson(changeRequest.changes),
            requestedBy: changeRequest.requestedBy,
            requestedAt: changeRequest.createdAt
        },
        startedAt: instance.startedAt,
        completedAt: instance.completedAt
    }
END FUNCTION
```

---

## Алгоритм 7: Отмена запроса на утверждение

```
FUNCTION cancelChangeRequest(instanceId):
    // Валидация
    IF instanceId IS NULL:
        RETURN ERROR(400, "Instance ID is required")
    
    // Получение WorkflowInstance
    instance = workflowInstanceRepository.findById(instanceId)
    IF instance IS NULL:
        RETURN ERROR(404, "Workflow instance not found")
    
    // Получение ChangeRequest
    changeRequest = changeRequestRepository.findById(instance.changeRequestId)
    
    // Получение текущего пользователя
    userId = SecurityUtils.getCurrentUserId()
    
    // Проверка, что пользователь является инициатором
    IF changeRequest.requestedBy != userId:
        RETURN ERROR(403, "Only the requester can cancel the change request")
    
    // Проверка статуса
    IF instance.status NOT IN [PENDING, IN_PROGRESS]:
        RETURN ERROR(400, "Cannot cancel workflow in status: " + instance.status)
    
    // Проверка, что процесс еще не начат или на первом шаге
    // (можно разрешить отмену на любом этапе, зависит от бизнес-логики)
    IF instance.status == IN_PROGRESS AND instance.currentStep > 1:
        // Можно разрешить или запретить
        // RETURN ERROR(400, "Cannot cancel workflow that has progressed beyond first step")
    END IF
    
    // Обновление статусов
    instance.status = CANCELLED
    instance.completedAt = currentTimestamp()
    instance.updatedAt = currentTimestamp()
    workflowInstanceRepository.save(instance)
    
    changeRequest.status = CANCELLED
    changeRequest.updatedAt = currentTimestamp()
    changeRequestRepository.save(changeRequest)
    
    // Уведомление согласующих об отмене (если процесс начался)
    IF instance.status == IN_PROGRESS:
        currentStep = workflowStepRepository.findByWorkflowIdAndOrder(
            instance.workflowId, instance.currentStep
        )
        notifyApprovers(instance, currentStep, "cancelled")
    END IF
    
    // Логирование
    record = recordRepository.findById(instance.recordId)
    auditLogService.logAction(
        DELETE, WORKFLOW_INSTANCE, instanceId,
        "Workflow cancelled by requester", record.modelId, null
    )
    
    RETURN { success: TRUE, message: "Change request cancelled" }
END FUNCTION
```

---

## Алгоритм 8: Активация/деактивация Workflow

```
FUNCTION activateWorkflow(workflowId):
    // Валидация
    IF workflowId IS NULL:
        RETURN ERROR(400, "Workflow ID is required")
    
    // Получение workflow
    workflow = workflowRepository.findById(workflowId)
    IF workflow IS NULL:
        RETURN ERROR(404, "Workflow not found")
    
    // Проверка наличия активных экземпляров
    activeInstances = workflowInstanceRepository.findActiveByWorkflowId(workflowId)
    IF activeInstances IS NOT EMPTY:
        RETURN ERROR(400, "Cannot modify workflow with active instances")
    
    // Активация
    workflow.status = ACTIVE
    workflow.updatedAt = currentTimestamp()
    workflowRepository.save(workflow)
    
    // Логирование
    auditLogService.logAction(
        UPDATE, WORKFLOW, workflowId,
        "Workflow activated", workflow.modelId, { status: "ACTIVE" }
    )
    
    RETURN workflowResponse(workflow)
END FUNCTION

FUNCTION deactivateWorkflow(workflowId):
    // Аналогично activateWorkflow, но статус = INACTIVE
    // Проверка активных экземпляров не требуется для деактивации
    // (можно деактивировать, но новые экземпляры создаваться не будут)
END FUNCTION
```

---

## Алгоритм 9: Уведомление согласующих

```
FUNCTION notifyApprovers(instance, step, action = "pending"):
    // Получение пользователей с нужной ролью
    usersWithRole = userRoleRepository.findByRoleId(step.roleId)
    
    // Получение информации о записи и изменениях
    record = recordRepository.findById(instance.recordId)
    changeRequest = changeRequestRepository.findById(instance.changeRequestId)
    requester = userRepository.findById(changeRequest.requestedBy)
    
    // Формирование сообщения
    message = buildNotificationMessage(instance, record, changeRequest, requester, action)
    
    // Создание уведомлений для каждого согласующего
    FOR EACH user IN usersWithRole:
        // Пропускаем инициатора, если он имеет нужную роль
        IF user.id == changeRequest.requestedBy:
            CONTINUE
        END IF
        
        // Создание уведомления (будет реализовано в системе уведомлений)
        notification = {
            userId: user.id,
            type: "WORKFLOW_APPROVAL_REQUIRED",
            title: "Approval required for " + record.name,
            message: message,
            metadata: {
                workflowInstanceId: instance.id,
                recordId: instance.recordId,
                stepOrder: step.stepOrder,
                action: action
            }
        }
        
        // notificationService.createNotification(notification)
        // Пока просто логируем
        log.info("Notification created for user: " + user.id)
    END FOR
END FUNCTION

FUNCTION buildNotificationMessage(instance, record, changeRequest, requester, action):
    IF action == "pending":
        RETURN "User " + requester.username + " requested approval for changes to record " + 
               record.name + ". Reason: " + changeRequest.reason
    ELSE IF action == "cancelled":
        RETURN "Change request for record " + record.name + " has been cancelled by " + 
               requester.username
    ELSE:
        RETURN "Workflow update for record " + record.name
    END IF
END FUNCTION
```

---

## Структуры данных

### WorkflowRequest
```
{
    name: String (3-255 chars, required)
    description: String (max 1000 chars, optional)
    modelId: UUID (required)
    steps: [
        {
            order: Integer (required, sequential)
            roleId: UUID (required)
            actionType: String (CREATE|UPDATE|DELETE|ANY, required)
            isRequired: Boolean (default: true)
            canDelegate: Boolean (default: false)
        }
    ]
}
```

### ChangeRequestInput
```
{
    recordId: UUID (required)
    changes: JSON Object (required)
    reason: String (max 1000 chars, required)
}
```

### ApprovalInput
```
{
    instanceId: UUID (required)
    comment: String (max 1000 chars, optional for approval, required for rejection)
    action: String (APPROVE|REJECT, required)
}
```

---

**Следующий шаг:** SPARC Фаза 3 - Architecture
