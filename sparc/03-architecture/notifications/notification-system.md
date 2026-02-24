# Архитектура: Система уведомлений

**Дата создания:** 2026-02-03  
**Статус:** В разработке  
**Связанная спецификация:** `sparc/01-specification/notifications/notification-system.md`  
**Связанный псевдокод:** `sparc/02-pseudocode/notifications/notification-system.md`

---

## Database Layer

### Таблица: notifications

```sql
CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'UNREAD',
    metadata TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at TIMESTAMP,
    CONSTRAINT notifications_type_check CHECK (type IN (
        'WORKFLOW_APPROVAL_REQUIRED', 'WORKFLOW_APPROVED', 'WORKFLOW_REJECTED',
        'ROLE_ASSIGNED', 'PERMISSION_GRANTED', 'DATA_CHANGED',
        'SYSTEM_ERROR', 'SYSTEM_WARNING'
    )),
    CONSTRAINT notifications_status_check CHECK (status IN ('UNREAD', 'READ', 'DELETED'))
);

CREATE INDEX idx_notifications_user ON notifications(user_id);
CREATE INDEX idx_notifications_status ON notifications(user_id, status);
CREATE INDEX idx_notifications_created_at ON notifications(created_at DESC);
CREATE INDEX idx_notifications_type ON notifications(type);
CREATE INDEX idx_notifications_user_status_created ON notifications(user_id, status, created_at DESC);
```

**Описание:**
- Хранит все уведомления пользователей
- `metadata` хранится как JSON строка (TEXT для H2, JSONB для PostgreSQL)
- Каскадное удаление при удалении пользователя
- Индексы для быстрого поиска по пользователю, статусу и дате

---

## Entity Layer

### Notification Entity

```java
@Entity
@Table(name = "notifications", indexes = {
    @Index(name = "idx_notifications_user", columnList = "user_id"),
    @Index(name = "idx_notifications_status", columnList = "user_id, status"),
    @Index(name = "idx_notifications_created_at", columnList = "created_at")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private Type type;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Status status = Status.UNREAD;

    @Column(columnDefinition = "TEXT")
    private String metadata; // JSON string

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    public enum Type {
        WORKFLOW_APPROVAL_REQUIRED,
        WORKFLOW_APPROVED,
        WORKFLOW_REJECTED,
        ROLE_ASSIGNED,
        PERMISSION_GRANTED,
        DATA_CHANGED,
        SYSTEM_ERROR,
        SYSTEM_WARNING
    }

    public enum Status {
        UNREAD, READ, DELETED
    }
}
```

**Описание:**
- Связь с User через ManyToOne
- Enum для типов и статусов
- metadata как JSON строка (парсится в DTO)

---

## Repository Layer

### NotificationRepository

```java
@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId " +
           "ORDER BY n.status ASC, n.createdAt DESC")
    Page<Notification> findByUserIdOrderByStatusAndCreatedAt(
        @Param("userId") UUID userId, 
        Pageable pageable
    );
    
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId " +
           "AND n.status = :status " +
           "ORDER BY n.createdAt DESC")
    Page<Notification> findByUserIdAndStatus(
        @Param("userId") UUID userId,
        @Param("status") Notification.Status status,
        Pageable pageable
    );
    
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId " +
           "AND n.type = :type " +
           "ORDER BY n.createdAt DESC")
    Page<Notification> findByUserIdAndType(
        @Param("userId") UUID userId,
        @Param("type") Notification.Type type,
        Pageable pageable
    );
    
    @Query("SELECT COUNT(n) FROM Notification n WHERE n.user.id = :userId " +
           "AND n.status = 'UNREAD'")
    long countUnreadByUserId(@Param("userId") UUID userId);
    
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId " +
           "AND n.status = 'UNREAD'")
    List<Notification> findUnreadByUserId(@Param("userId") UUID userId);
    
    @Query("SELECT n FROM Notification n WHERE n.createdAt < :cutoffDate")
    List<Notification> findOldNotifications(@Param("cutoffDate") LocalDateTime cutoffDate);
    
    @Modifying
    @Query("UPDATE Notification n SET n.status = 'READ', n.readAt = :readAt " +
           "WHERE n.user.id = :userId AND n.status = 'UNREAD'")
    int markAllAsRead(@Param("userId") UUID userId, @Param("readAt") LocalDateTime readAt);
}
```

**Описание:**
- Методы для получения уведомлений с фильтрацией и пагинацией
- Подсчет непрочитанных
- Поиск старых уведомлений для очистки
- Массовое обновление статуса

---

## Service Layer

### NotificationService

```java
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public NotificationResponse createNotification(
            UUID userId, 
            Notification.Type type, 
            String title, 
            String message, 
            Map<String, Object> metadata) {
        // Реализация согласно псевдокоду Алгоритм 1
    }

    public PagedResponse<NotificationResponse> getNotifications(
            UUID userId,
            Notification.Status status,
            Notification.Type type,
            int page,
            int size) {
        // Реализация согласно псевдокоду Алгоритм 2
    }

    public NotificationResponse markAsRead(UUID notificationId, UUID userId) {
        // Реализация согласно псевдокоду Алгоритм 3
    }

    public int markAllAsRead(UUID userId) {
        // Реализация согласно псевдокоду Алгоритм 4
    }

    public void deleteNotification(UUID notificationId, UUID userId) {
        // Реализация согласно псевдокоду Алгоритм 5
    }

    public long getUnreadCount(UUID userId) {
        // Реализация согласно псевдокоду Алгоритм 6
    }

    public void notifyWorkflowApprovers(
            WorkflowInstance instance,
            ChangeRequest changeRequest,
            String action) {
        // Реализация согласно псевдокоду Алгоритм 7
    }

    @Scheduled(cron = "0 0 2 * * ?") // Каждый день в 2:00
    public void cleanupOldNotifications() {
        // Реализация согласно псевдокоду Алгоритм 8
    }
}
```

**Описание:**
- Основной сервис для управления уведомлениями
- Интеграция с Workflow через `notifyWorkflowApprovers`
- Автоматическая очистка старых уведомлений по расписанию

---

## Controller Layer

### NotificationController

```java
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Notifications", description = "API для управления уведомлениями")
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping
    @Operation(summary = "Создать уведомление (внутренний API)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<NotificationResponse> createNotification(
            @Valid @RequestBody CreateNotificationRequest request) {
        // Внутренний API для создания уведомлений сервисами
    }

    @GetMapping
    @Operation(summary = "Получить список уведомлений текущего пользователя")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<PagedResponse<NotificationResponse>> getNotifications(
            @RequestParam(required = false) Notification.Status status,
            @RequestParam(required = false) Notification.Type type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") @Max(100) int size) {
        // Получение списка уведомлений
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Получить количество непрочитанных уведомлений")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UnreadCountResponse> getUnreadCount() {
        // Подсчет непрочитанных
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Отметить уведомление как прочитанное")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificationResponse> markAsRead(@PathVariable UUID id) {
        // Отметка как прочитанного
    }

    @PostMapping("/mark-all-read")
    @Operation(summary = "Отметить все уведомления как прочитанные")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<MarkAllReadResponse> markAllAsRead() {
        // Массовая отметка
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить уведомление")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteNotification(@PathVariable UUID id) {
        // Удаление уведомления
    }
}
```

**Описание:**
- REST API для работы с уведомлениями
- Все endpoints требуют аутентификации
- Проверка прав доступа на уровне сервиса

---

## DTO Layer

### CreateNotificationRequest

```java
@Data
public class CreateNotificationRequest {
    
    @NotNull(message = "User ID is required")
    private UUID userId;
    
    @NotNull(message = "Type is required")
    private Notification.Type type;
    
    @NotBlank(message = "Title is required")
    @Size(min = 1, max = 255, message = "Title must be between 1 and 255 characters")
    private String title;
    
    @NotBlank(message = "Message is required")
    @Size(min = 1, max = 2000, message = "Message must be between 1 and 2000 characters")
    private String message;
    
    private Map<String, Object> metadata;
}
```

### NotificationResponse

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private UUID id;
    private UUID userId;
    private Notification.Type type;
    private String title;
    private String message;
    private Notification.Status status;
    private Map<String, Object> metadata;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;
}
```

### UnreadCountResponse

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnreadCountResponse {
    private long count;
}
```

### MarkAllReadResponse

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MarkAllReadResponse {
    private int updatedCount;
}
```

---

## Интеграции

### 7.1 WorkflowInstanceService

Интеграция через вызов `NotificationService.notifyWorkflowApprovers()`:

```java
// В WorkflowInstanceService.approveChanges()
if (isLastStep) {
    // ... применение изменений ...
    
    // Уведомление инициатору об утверждении
    notificationService.createNotification(
        changeRequest.getRequestedBy().getId(),
        Notification.Type.WORKFLOW_APPROVED,
        "Changes approved for " + recordName,
        "Your change request has been approved and applied.",
        Map.of("workflowInstanceId", instance.getId(), "recordId", record.getId())
    );
} else {
    // Уведомление согласующим следующего шага
    notificationService.notifyWorkflowApprovers(instance, changeRequest, "pending");
}
```

### 7.2 UserRoleService

Интеграция при назначении роли:

```java
// В UserRoleService.assignRoleToUser()
notificationService.createNotification(
    userId,
    Notification.Type.ROLE_ASSIGNED,
    "Role assigned",
    "You have been assigned the role: " + role.getName(),
    Map.of("roleId", role.getId())
);
```

---

## Конфигурация

### Scheduled Tasks

```java
@Configuration
@EnableScheduling
public class NotificationConfig {
    
    // Очистка старых уведомлений настраивается через @Scheduled в NotificationService
}
```

---

## Тестирование

### Unit Tests

- `NotificationServiceTest` - тесты всех методов сервиса
- Тесты валидации
- Тесты фильтрации и пагинации
- Тесты массовых операций

### Integration Tests

- `NotificationControllerTest` - тесты REST API
- Тесты безопасности (доступ только к своим уведомлениям)
- Тесты интеграции с Workflow

---

**Версия:** 1.0  
**Дата:** 2026-02-03
