# Псевдокод: Система уведомлений

**Дата создания:** 2026-02-03  
**Статус:** В разработке  
**Связанная спецификация:** `sparc/01-specification/notifications/notification-system.md`

---

## Алгоритм 1: Создание уведомления

```
FUNCTION createNotification(userId, type, title, message, metadata):
    // Валидация входных данных
    IF userId IS NULL:
        RETURN ERROR(400, "User ID is required")
    
    IF type IS NULL OR type NOT IN [WORKFLOW_APPROVAL_REQUIRED, WORKFLOW_APPROVED, 
                                     WORKFLOW_REJECTED, ROLE_ASSIGNED, PERMISSION_GRANTED, 
                                     DATA_CHANGED, SYSTEM_ERROR, SYSTEM_WARNING]:
        RETURN ERROR(400, "Invalid notification type")
    
    IF title IS NULL OR title.trim().isEmpty():
        RETURN ERROR(400, "Title is required")
    
    IF title.length > 255:
        RETURN ERROR(400, "Title must not exceed 255 characters")
    
    IF message IS NULL OR message.trim().isEmpty():
        RETURN ERROR(400, "Message is required")
    
    IF message.length > 2000:
        RETURN ERROR(400, "Message must not exceed 2000 characters")
    
    // Проверка существования пользователя
    user = userRepository.findById(userId)
    IF user IS NULL:
        RETURN ERROR(404, "User not found")
    
    // Проверка на дубликаты (опционально, по metadata)
    IF metadata IS NOT NULL:
        existingNotification = notificationRepository.findDuplicate(
            userId, type, metadata, last24Hours
        )
        IF existingNotification IS NOT NULL:
            // Возвращаем существующее уведомление или создаем новое
            // В зависимости от бизнес-логики
            RETURN existingNotification
    END IF
    
    // Создание уведомления
    notification = Notification.builder()
        .id = generateUUID()
        .userId = userId
        .type = type
        .title = title.trim()
        .message = message.trim()
        .status = UNREAD
        .metadata = serializeToJson(metadata)
        .createdAt = currentTimestamp()
        .readAt = NULL
        .build()
    
    notification = notificationRepository.save(notification)
    
    // Логирование (опционально)
    log.info("Notification created: {} for user: {}", notification.id, userId)
    
    RETURN notificationResponse(notification)
END FUNCTION
```

---

## Алгоритм 2: Получение списка уведомлений

```
FUNCTION getNotifications(userId, status, type, page, size):
    // Валидация входных данных
    IF userId IS NULL:
        userId = SecurityUtils.getCurrentUserId()
        IF userId IS NULL:
            RETURN ERROR(401, "Unauthorized")
    
    // Нормализация параметров
    IF page IS NULL:
        page = 0
    
    IF size IS NULL:
        size = 20
    
    IF size > 100:
        size = 100
    
    // Построение запроса
    query = notificationRepository.createQuery()
    query.where(userId = userId)
    
    IF status IS NOT NULL AND status != "ALL":
        query.where(status = status)
    END IF
    
    IF type IS NOT NULL:
        query.where(type = type)
    END IF
    
    // Сортировка: непрочитанные сначала, затем по дате создания (DESC)
    query.orderBy(status ASC, createdAt DESC)
    
    // Пагинация
    pageable = createPageable(page, size)
    result = query.findAll(pageable)
    
    // Преобразование в DTO
    notifications = result.content.map(notification => 
        notificationResponse(notification)
    )
    
    // Формирование ответа с пагинацией
    response = {
        content: notifications,
        page: {
            number: result.number,
            size: result.size,
            totalElements: result.totalElements,
            totalPages: result.totalPages
        }
    }
    
    RETURN response
END FUNCTION
```

---

## Алгоритм 3: Отметка уведомления как прочитанного

```
FUNCTION markAsRead(notificationId, userId):
    // Валидация входных данных
    IF notificationId IS NULL:
        RETURN ERROR(400, "Notification ID is required")
    
    IF userId IS NULL:
        userId = SecurityUtils.getCurrentUserId()
        IF userId IS NULL:
            RETURN ERROR(401, "Unauthorized")
    
    // Получение уведомления
    notification = notificationRepository.findById(notificationId)
    IF notification IS NULL:
        RETURN ERROR(404, "Notification not found")
    
    // Проверка прав доступа
    IF notification.userId != userId:
        RETURN ERROR(403, "You don't have access to this notification")
    
    // Проверка статуса
    IF notification.status == READ:
        // Уже прочитано, возвращаем как есть
        RETURN notificationResponse(notification)
    END IF
    
    // Обновление статуса
    notification.status = READ
    notification.readAt = currentTimestamp()
    notification = notificationRepository.save(notification)
    
    RETURN notificationResponse(notification)
END FUNCTION
```

---

## Алгоритм 4: Массовая отметка как прочитанных

```
FUNCTION markAllAsRead(userId):
    // Валидация входных данных
    IF userId IS NULL:
        userId = SecurityUtils.getCurrentUserId()
        IF userId IS NULL:
            RETURN ERROR(401, "Unauthorized")
    
    // Получение всех непрочитанных уведомлений
    unreadNotifications = notificationRepository.findByUserIdAndStatus(
        userId, UNREAD
    )
    
    IF unreadNotifications IS EMPTY:
        RETURN { updatedCount: 0 }
    END IF
    
    // Массовое обновление
    currentTime = currentTimestamp()
    FOR EACH notification IN unreadNotifications:
        notification.status = READ
        notification.readAt = currentTime
    END FOR
    
    notificationRepository.saveAll(unreadNotifications)
    
    RETURN { updatedCount: unreadNotifications.size() }
END FUNCTION
```

---

## Алгоритм 5: Удаление уведомления

```
FUNCTION deleteNotification(notificationId, userId):
    // Валидация входных данных
    IF notificationId IS NULL:
        RETURN ERROR(400, "Notification ID is required")
    
    IF userId IS NULL:
        userId = SecurityUtils.getCurrentUserId()
        IF userId IS NULL:
            RETURN ERROR(401, "Unauthorized")
    
    // Получение уведомления
    notification = notificationRepository.findById(notificationId)
    IF notification IS NULL:
        RETURN ERROR(404, "Notification not found")
    
    // Проверка прав доступа
    IF notification.userId != userId:
        RETURN ERROR(403, "You don't have access to this notification")
    
    // Удаление
    notificationRepository.delete(notification)
    
    RETURN HTTP 204 No Content
END FUNCTION
```

---

## Алгоритм 6: Подсчет непрочитанных уведомлений

```
FUNCTION getUnreadCount(userId):
    // Валидация входных данных
    IF userId IS NULL:
        userId = SecurityUtils.getCurrentUserId()
        IF userId IS NULL:
            RETURN ERROR(401, "Unauthorized")
    
    // Подсчет непрочитанных уведомлений
    count = notificationRepository.countByUserIdAndStatus(
        userId, UNREAD
    )
    
    RETURN { count: count }
END FUNCTION
```

---

## Алгоритм 7: Создание уведомлений для workflow

```
FUNCTION notifyWorkflowApprovers(workflowInstance, changeRequest, action):
    // action может быть: "pending", "approved", "rejected", "cancelled"
    
    // Получение текущего шага
    currentStep = workflowStepRepository.findByWorkflowIdAndStepOrder(
        workflowInstance.workflowId, workflowInstance.currentStep
    )
    
    IF currentStep IS NULL:
        log.error("Current step not found for workflow instance: {}", workflowInstance.id)
        RETURN
    END IF
    
    // Получение пользователей с требуемой ролью
    usersWithRole = userRoleService.getUsersByRoleId(currentStep.roleId)
    
    IF usersWithRole IS EMPTY:
        log.warn("No users found with role: {}", currentStep.roleId)
        RETURN
    END IF
    
    // Получение записи
    record = recordRepository.findById(workflowInstance.recordId)
    IF record IS NULL:
        log.error("Record not found: {}", workflowInstance.recordId)
        RETURN
    END IF
    
    // Получение инициатора
    requester = userRepository.findById(changeRequest.requestedBy)
    IF requester IS NULL:
        log.error("Requester not found: {}", changeRequest.requestedBy)
        RETURN
    END IF
    
    // Построение сообщения
    message = buildNotificationMessage(
        workflowInstance, record, changeRequest, requester, action
    )
    
    // Создание уведомлений для каждого согласующего
    FOR EACH user IN usersWithRole:
        // Пропускаем инициатора, если он имеет нужную роль
        IF user.id == changeRequest.requestedBy:
            CONTINUE
        END IF
        
        // Создание уведомления
        metadata = {
            workflowInstanceId: workflowInstance.id,
            recordId: workflowInstance.recordId,
            changeRequestId: changeRequest.id,
            stepOrder: currentStep.stepOrder,
            action: action
        }
        
        notificationType = getNotificationTypeForAction(action)
        title = getNotificationTitleForAction(action, record)
        
        createNotification(
            userId: user.id,
            type: notificationType,
            title: title,
            message: message,
            metadata: metadata
        )
    END FOR
END FUNCTION

FUNCTION getNotificationTypeForAction(action):
    IF action == "pending":
        RETURN "WORKFLOW_APPROVAL_REQUIRED"
    ELSE IF action == "approved":
        RETURN "WORKFLOW_APPROVED"
    ELSE IF action == "rejected":
        RETURN "WORKFLOW_REJECTED"
    ELSE:
        RETURN "WORKFLOW_APPROVAL_REQUIRED"
    END IF
END FUNCTION

FUNCTION getNotificationTitleForAction(action, record):
    recordName = extractRecordName(record)
    
    IF action == "pending":
        RETURN "Approval required for " + recordName
    ELSE IF action == "approved":
        RETURN "Changes approved for " + recordName
    ELSE IF action == "rejected":
        RETURN "Changes rejected for " + recordName
    ELSE:
        RETURN "Workflow update for " + recordName
    END IF
END FUNCTION

FUNCTION buildNotificationMessage(instance, record, changeRequest, requester, action):
    recordName = extractRecordName(record)
    
    IF action == "pending":
        RETURN "User " + requester.username + " requested approval for changes to record " + 
               recordName + ". Reason: " + changeRequest.reason
    ELSE IF action == "approved":
        RETURN "Changes to record " + recordName + " have been approved and applied."
    ELSE IF action == "rejected":
        RETURN "Changes to record " + recordName + " have been rejected."
    ELSE IF action == "cancelled":
        RETURN "Change request for record " + recordName + " has been cancelled by " + 
               requester.username
    ELSE:
        RETURN "Workflow update for record " + recordName
    END IF
END FUNCTION
```

---

## Алгоритм 8: Очистка старых уведомлений

```
FUNCTION cleanupOldNotifications():
    // Запускается по расписанию (например, раз в день)
    
    cutoffDate = currentDate() - 90 days
    
    // Получение всех уведомлений старше 90 дней
    oldNotifications = notificationRepository.findByCreatedAtBefore(cutoffDate)
    
    IF oldNotifications IS EMPTY:
        RETURN { deletedCount: 0 }
    END IF
    
    // Удаление
    deletedCount = oldNotifications.size()
    notificationRepository.deleteAll(oldNotifications)
    
    log.info("Cleaned up {} old notifications", deletedCount)
    
    RETURN { deletedCount: deletedCount }
END FUNCTION
```

---

## Структуры данных

### CreateNotificationRequest (внутренний)
```
{
    userId: UUID (required)
    type: String (required, enum)
    title: String (required, 1-255 chars)
    message: String (required, 1-2000 chars)
    metadata: Object (optional, JSON)
}
```

### NotificationResponse
```
{
    id: UUID
    userId: UUID
    type: String
    title: String
    message: String
    status: String (UNREAD, READ, DELETED)
    metadata: Object (JSON)
    createdAt: Timestamp
    readAt: Timestamp (nullable)
}
```

### UnreadCountResponse
```
{
    count: Integer
}
```

---

**Версия:** 1.0  
**Дата:** 2026-02-03
