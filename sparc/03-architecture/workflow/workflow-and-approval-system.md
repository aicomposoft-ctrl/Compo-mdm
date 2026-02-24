# Архитектура: Workflow и процессы утверждения

## Связь с предыдущими фазами

- **Спецификация**: `sparc/01-specification/workflow/workflow-and-approval-system.md`
- **Псевдокод**: `sparc/02-pseudocode/workflow/workflow-and-approval-system.md`
- **Фаза**: Architecture Phase
- **Статус**: В разработке

---

## Обзор архитектуры

Система Workflow состоит из следующих компонентов:

1. **Database Layer** - 5 таблиц для хранения workflow, шагов, запросов и утверждений
2. **Entity Layer** - JPA сущности для всех таблиц
3. **Repository Layer** - доступ к данным с кастомными запросами
4. **Service Layer** - бизнес-логика workflow и утверждений
5. **Controller Layer** - REST API endpoints
6. **Integration Layer** - интеграция с AuditLog, Permissions, Notifications

---

## Схема базы данных

### Таблица: workflows

```sql
CREATE TABLE workflows (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    description TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'INACTIVE', -- ACTIVE, INACTIVE
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT workflows_model_name_unique UNIQUE (model_id, name)
);

CREATE INDEX idx_workflows_model ON workflows(model_id);
CREATE INDEX idx_workflows_status ON workflows(status);
CREATE INDEX idx_workflows_created_by ON workflows(created_by);
```

**Описание:**
- Хранит шаблоны workflow для моделей данных
- Статус ACTIVE означает, что workflow может использоваться
- Один workflow на модель с уникальным именем

---

### Таблица: workflow_steps

```sql
CREATE TABLE workflow_steps (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    workflow_id UUID NOT NULL REFERENCES workflows(id) ON DELETE CASCADE,
    step_order INTEGER NOT NULL,
    role_id UUID NOT NULL REFERENCES roles(id),
    action_type VARCHAR(50) NOT NULL, -- CREATE, UPDATE, DELETE, ANY
    is_required BOOLEAN DEFAULT TRUE,
    can_delegate BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT workflow_steps_workflow_order_unique UNIQUE (workflow_id, step_order)
);

CREATE INDEX idx_workflow_steps_workflow ON workflow_steps(workflow_id);
CREATE INDEX idx_workflow_steps_role ON workflow_steps(role_id);
CREATE INDEX idx_workflow_steps_order ON workflow_steps(workflow_id, step_order);
```

**Описание:**
- Шаги в процессе утверждения
- Порядок шагов определяется step_order (1, 2, 3...)
- Каждый шаг требует утверждения от определенной роли
- action_type определяет, для каких операций применяется шаг

---

### Таблица: change_requests

```sql
CREATE TABLE change_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    changes TEXT NOT NULL, -- JSON с изменениями (TEXT для H2, JSONB для PostgreSQL)
    reason TEXT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING', -- PENDING, IN_PROGRESS, APPROVED, REJECTED, CANCELLED
    requested_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_change_requests_record ON change_requests(record_id);
CREATE INDEX idx_change_requests_status ON change_requests(status);
CREATE INDEX idx_change_requests_requested_by ON change_requests(requested_by);
CREATE INDEX idx_change_requests_created_at ON change_requests(created_at);
```

**Описание:**
- Запросы на изменение записей
- changes хранится как JSON строка
- reason - обоснование изменений
- Статус отслеживает прогресс утверждения

---

### Таблица: workflow_instances

```sql
CREATE TABLE workflow_instances (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    workflow_id UUID NOT NULL REFERENCES workflows(id),
    change_request_id UUID NOT NULL REFERENCES change_requests(id),
    record_id UUID NOT NULL REFERENCES records(id),
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING', -- PENDING, IN_PROGRESS, APPROVED, REJECTED, CANCELLED
    current_step INTEGER,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_workflow_instances_workflow ON workflow_instances(workflow_id);
CREATE INDEX idx_workflow_instances_change_request ON workflow_instances(change_request_id);
CREATE INDEX idx_workflow_instances_record ON workflow_instances(record_id);
CREATE INDEX idx_workflow_instances_status ON workflow_instances(status);
CREATE INDEX idx_workflow_instances_active ON workflow_instances(record_id, status) WHERE status IN ('PENDING', 'IN_PROGRESS');
```

**Описание:**
- Экземпляры workflow для конкретных записей
- current_step указывает на текущий шаг (1-based)
- status отслеживает состояние процесса утверждения

---

### Таблица: workflow_approvals

```sql
CREATE TABLE workflow_approvals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    instance_id UUID NOT NULL REFERENCES workflow_instances(id) ON DELETE CASCADE,
    step_id UUID NOT NULL REFERENCES workflow_steps(id),
    approver_id UUID NOT NULL REFERENCES users(id),
    status VARCHAR(50) NOT NULL, -- APPROVED, REJECTED
    comment TEXT,
    approved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_workflow_approvals_instance ON workflow_approvals(instance_id);
CREATE INDEX idx_workflow_approvals_step ON workflow_approvals(step_id);
CREATE INDEX idx_workflow_approvals_approver ON workflow_approvals(approver_id);
CREATE INDEX idx_workflow_approvals_status ON workflow_approvals(status);
```

**Описание:**
- Решения согласующих по каждому шагу
- Хранит комментарии при утверждении/отклонении
- Связывает экземпляр, шаг и согласующего

---

## Entity Layer

### Workflow Entity

```java
@Entity
@Table(name = "workflows", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"model_id", "name"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Workflow {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @Column(nullable = false, length = 255)
    private String name;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private Model model;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Builder.Default
    private Status status = Status.INACTIVE;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @OneToMany(mappedBy = "workflow", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WorkflowStep> steps = new ArrayList<>();
    
    public enum Status {
        ACTIVE, INACTIVE
    }
}
```

---

### WorkflowStep Entity

```java
@Entity
@Table(name = "workflow_steps", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"workflow_id", "step_order"})
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowStep {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", nullable = false)
    private Workflow workflow;
    
    @Column(name = "step_order", nullable = false)
    private Integer stepOrder;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 50)
    private ActionType actionType;
    
    @Column(name = "is_required", nullable = false)
    @Builder.Default
    private Boolean isRequired = true;
    
    @Column(name = "can_delegate", nullable = false)
    @Builder.Default
    private Boolean canDelegate = false;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    public enum ActionType {
        CREATE, UPDATE, DELETE, ANY
    }
}
```

---

### ChangeRequest Entity

```java
@Entity
@Table(name = "change_requests")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChangeRequest {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "record_id", nullable = false)
    private Record record;
    
    @Column(nullable = false, columnDefinition = "TEXT")
    private String changes; // JSON string
    
    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Builder.Default
    private Status status = Status.PENDING;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by", nullable = false)
    private User requestedBy;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @OneToOne(mappedBy = "changeRequest", cascade = CascadeType.ALL)
    private WorkflowInstance workflowInstance;
    
    public enum Status {
        PENDING, IN_PROGRESS, APPROVED, REJECTED, CANCELLED
    }
}
```

---

### WorkflowInstance Entity

```java
@Entity
@Table(name = "workflow_instances")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowInstance {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", nullable = false)
    private Workflow workflow;
    
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "change_request_id", nullable = false, unique = true)
    private ChangeRequest changeRequest;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "record_id", nullable = false)
    private Record record;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Builder.Default
    private Status status = Status.PENDING;
    
    @Column(name = "current_step")
    private Integer currentStep;
    
    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;
    
    @Column(name = "completed_at")
    private LocalDateTime completedAt;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @OneToMany(mappedBy = "instance", cascade = CascadeType.ALL)
    private List<WorkflowApproval> approvals = new ArrayList<>();
    
    public enum Status {
        PENDING, IN_PROGRESS, APPROVED, REJECTED, CANCELLED
    }
}
```

---

### WorkflowApproval Entity

```java
@Entity
@Table(name = "workflow_approvals")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowApproval {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "instance_id", nullable = false)
    private WorkflowInstance instance;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "step_id", nullable = false)
    private WorkflowStep step;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approver_id", nullable = false)
    private User approver;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private Status status;
    
    @Column(columnDefinition = "TEXT")
    private String comment;
    
    @Column(name = "approved_at", nullable = false)
    private LocalDateTime approvedAt;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    public enum Status {
        APPROVED, REJECTED
    }
}
```

---

## Repository Layer

### WorkflowRepository

```java
@Repository
public interface WorkflowRepository extends JpaRepository<Workflow, UUID> {
    
    Optional<Workflow> findByModelIdAndName(UUID modelId, String name);
    
    List<Workflow> findByModelId(UUID modelId);
    
    @Query("SELECT w FROM Workflow w WHERE w.model.id = :modelId AND w.status = 'ACTIVE'")
    Optional<Workflow> findActiveByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT COUNT(w) FROM Workflow w WHERE w.model.id = :modelId")
    long countByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT w FROM Workflow w WHERE w.status = :status")
    List<Workflow> findByStatus(@Param("status") Workflow.Status status);
}
```

---

### WorkflowStepRepository

```java
@Repository
public interface WorkflowStepRepository extends JpaRepository<WorkflowStep, UUID> {
    
    List<WorkflowStep> findByWorkflowIdOrderByStepOrder(UUID workflowId);
    
    Optional<WorkflowStep> findByWorkflowIdAndStepOrder(UUID workflowId, Integer stepOrder);
    
    @Query("SELECT COUNT(ws) FROM WorkflowStep ws WHERE ws.workflow.id = :workflowId")
    long countByWorkflowId(@Param("workflowId") UUID workflowId);
    
    void deleteByWorkflowId(UUID workflowId);
}
```

---

### ChangeRequestRepository

```java
@Repository
public interface ChangeRequestRepository extends JpaRepository<ChangeRequest, UUID> {
    
    List<ChangeRequest> findByRecordId(UUID recordId);
    
    @Query("SELECT cr FROM ChangeRequest cr WHERE cr.record.id = :recordId ORDER BY cr.createdAt DESC")
    List<ChangeRequest> findByRecordIdOrderByCreatedAtDesc(@Param("recordId") UUID recordId);
    
    @Query("SELECT cr FROM ChangeRequest cr WHERE cr.status = :status")
    List<ChangeRequest> findByStatus(@Param("status") ChangeRequest.Status status);
    
    @Query("SELECT cr FROM ChangeRequest cr WHERE cr.requestedBy.id = :userId ORDER BY cr.createdAt DESC")
    Page<ChangeRequest> findByRequestedBy(@Param("userId") UUID userId, Pageable pageable);
}
```

---

### WorkflowInstanceRepository

```java
@Repository
public interface WorkflowInstanceRepository extends JpaRepository<WorkflowInstance, UUID> {
    
    @Query("SELECT wi FROM WorkflowInstance wi WHERE wi.record.id = :recordId " +
           "AND wi.status IN ('PENDING', 'IN_PROGRESS')")
    Optional<WorkflowInstance> findActiveByRecordId(@Param("recordId") UUID recordId);
    
    @Query("SELECT wi FROM WorkflowInstance wi WHERE wi.record.id = :recordId " +
           "ORDER BY wi.createdAt DESC")
    List<WorkflowInstance> findByRecordIdOrderByCreatedAtDesc(@Param("recordId") UUID recordId);
    
    @Query("SELECT wi FROM WorkflowInstance wi WHERE wi.workflow.id = :workflowId " +
           "AND wi.status IN ('PENDING', 'IN_PROGRESS')")
    List<WorkflowInstance> findActiveByWorkflowId(@Param("workflowId") UUID workflowId);
    
    @Query("SELECT wi FROM WorkflowInstance wi WHERE wi.record.id = :recordId " +
           "ORDER BY wi.createdAt DESC LIMIT 1")
    Optional<WorkflowInstance> findLastCompletedByRecordId(@Param("recordId") UUID recordId);
    
    @Query("SELECT wi FROM WorkflowInstance wi " +
           "JOIN wi.workflow.steps ws " +
           "WHERE wi.status IN ('PENDING', 'IN_PROGRESS') " +
           "AND ws.stepOrder = wi.currentStep " +
           "AND ws.role.id IN :roleIds")
    Page<WorkflowInstance> findPendingByRoleIds(@Param("roleIds") List<UUID> roleIds, Pageable pageable);
}
```

---

### WorkflowApprovalRepository

```java
@Repository
public interface WorkflowApprovalRepository extends JpaRepository<WorkflowApproval, UUID> {
    
    List<WorkflowApproval> findByInstanceId(UUID instanceId);
    
    @Query("SELECT wa FROM WorkflowApproval wa WHERE wa.instance.id = :instanceId " +
           "ORDER BY wa.approvedAt ASC")
    List<WorkflowApproval> findByInstanceIdOrderByApprovedAt(@Param("instanceId") UUID instanceId);
    
    @Query("SELECT wa FROM WorkflowApproval wa WHERE wa.instance.id = :instanceId " +
           "AND wa.step.id = :stepId")
    Optional<WorkflowApproval> findByInstanceIdAndStepId(@Param("instanceId") UUID instanceId, 
                                                         @Param("stepId") UUID stepId);
    
    @Query("SELECT wa FROM WorkflowApproval wa WHERE wa.approver.id = :approverId " +
           "ORDER BY wa.approvedAt DESC")
    Page<WorkflowApproval> findByApproverId(@Param("approverId") UUID approverId, Pageable pageable);
}
```

---

## Service Layer

### WorkflowService

```java
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class WorkflowService {
    
    private final WorkflowRepository workflowRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final ModelRepository modelRepository;
    private final RoleRepository roleRepository;
    private final WorkflowInstanceRepository workflowInstanceRepository;
    private final AuditLogService auditLogService;
    
    public WorkflowResponse createWorkflow(UUID modelId, CreateWorkflowRequest request) {
        // Валидация и создание workflow
        // См. псевдокод Алгоритм 1
    }
    
    public WorkflowResponse getWorkflowById(UUID id) {
        // Получение workflow с шагами
    }
    
    public List<WorkflowResponse> getWorkflowsByModelId(UUID modelId) {
        // Получение всех workflow для модели
    }
    
    public WorkflowResponse updateWorkflow(UUID id, UpdateWorkflowRequest request) {
        // Обновление workflow (только если нет активных экземпляров)
    }
    
    public void deleteWorkflow(UUID id) {
        // Удаление workflow (только если нет активных экземпляров)
    }
    
    public WorkflowResponse activateWorkflow(UUID id) {
        // Активация workflow
    }
    
    public WorkflowResponse deactivateWorkflow(UUID id) {
        // Деактивация workflow
    }
}
```

---

### ChangeRequestService

```java
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ChangeRequestService {
    
    private final ChangeRequestRepository changeRequestRepository;
    private final RecordRepository recordRepository;
    private final WorkflowService workflowService;
    private final WorkflowInstanceService workflowInstanceService;
    private final PermissionService permissionService;
    private final RecordService recordService;
    private final AuditLogService auditLogService;
    
    public ChangeRequestResponse submitForApproval(UUID recordId, SubmitChangeRequestRequest request) {
        // Отправка записи на утверждение
        // См. псевдокод Алгоритм 2
    }
    
    public ChangeRequestResponse getChangeRequestById(UUID id) {
        // Получение запроса по ID
    }
    
    public Page<ChangeRequestResponse> getChangeRequests(ChangeRequestFilters filters, Pageable pageable) {
        // Получение списка запросов с фильтрацией
    }
    
    public void cancelChangeRequest(UUID id) {
        // Отмена запроса
        // См. псевдокод Алгоритм 7
    }
}
```

---

### WorkflowInstanceService

```java
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class WorkflowInstanceService {
    
    private final WorkflowInstanceRepository workflowInstanceRepository;
    private final WorkflowApprovalRepository workflowApprovalRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final ChangeRequestRepository changeRequestRepository;
    private final RecordRepository recordRepository;
    private final UserRoleService userRoleService;
    private final RecordService recordService;
    private final AuditLogService auditLogService;
    
    public WorkflowInstanceResponse createInstance(UUID workflowId, UUID changeRequestId, UUID recordId) {
        // Создание экземпляра workflow
    }
    
    public ApprovalResponse approveChanges(UUID instanceId, ApprovalRequest request) {
        // Утверждение изменений
        // См. псевдокод Алгоритм 3
    }
    
    public ApprovalResponse rejectChanges(UUID instanceId, RejectionRequest request) {
        // Отклонение изменений
        // См. псевдокод Алгоритм 4
    }
    
    public WorkflowStatusResponse getApprovalStatus(UUID recordId) {
        // Получение статуса утверждения
        // См. псевдокод Алгоритм 6
    }
    
    public Page<WorkflowInstanceResponse> getPendingApprovals(PendingApprovalsFilters filters, Pageable pageable) {
        // Получение списка ожидающих утверждения
        // См. псевдокод Алгоритм 5
    }
    
    public List<WorkflowInstanceResponse> getHistoryByRecordId(UUID recordId) {
        // Получение истории утверждений для записи
    }
}
```

---

## Controller Layer

### WorkflowController

```java
@RestController
@RequestMapping("/api/v1/workflows")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Workflows", description = "API для управления workflow")
public class WorkflowController {
    
    private final WorkflowService workflowService;
    
    @PostMapping
    @Operation(summary = "Создать workflow")
    public ResponseEntity<WorkflowResponse> createWorkflow(
            @PathVariable UUID modelId,
            @Valid @RequestBody CreateWorkflowRequest request) {
        // ...
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Получить workflow по ID")
    public ResponseEntity<WorkflowResponse> getWorkflowById(@PathVariable UUID id) {
        // ...
    }
    
    @GetMapping("/models/{modelId}")
    @Operation(summary = "Получить workflow для модели")
    public ResponseEntity<List<WorkflowResponse>> getWorkflowsByModelId(@PathVariable UUID modelId) {
        // ...
    }
    
    @PutMapping("/{id}")
    @Operation(summary = "Обновить workflow")
    public ResponseEntity<WorkflowResponse> updateWorkflow(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateWorkflowRequest request) {
        // ...
    }
    
    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить workflow")
    public ResponseEntity<Void> deleteWorkflow(@PathVariable UUID id) {
        // ...
    }
    
    @PostMapping("/{id}/activate")
    @Operation(summary = "Активировать workflow")
    public ResponseEntity<WorkflowResponse> activateWorkflow(@PathVariable UUID id) {
        // ...
    }
    
    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Деактивировать workflow")
    public ResponseEntity<WorkflowResponse> deactivateWorkflow(@PathVariable UUID id) {
        // ...
    }
}
```

---

### ChangeRequestController

```java
@RestController
@RequestMapping("/api/v1/change-requests")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Change Requests", description = "API для управления запросами на изменение")
public class ChangeRequestController {
    
    private final ChangeRequestService changeRequestService;
    
    @PostMapping("/records/{recordId}")
    @Operation(summary = "Создать запрос на изменение")
    @PreAuthorize("hasPermission(#recordId, 'RECORD', 'UPDATE')")
    public ResponseEntity<ChangeRequestResponse> submitForApproval(
            @PathVariable UUID recordId,
            @Valid @RequestBody SubmitChangeRequestRequest request) {
        // ...
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Получить запрос по ID")
    public ResponseEntity<ChangeRequestResponse> getChangeRequestById(@PathVariable UUID id) {
        // ...
    }
    
    @GetMapping
    @Operation(summary = "Получить список запросов")
    public ResponseEntity<Page<ChangeRequestResponse>> getChangeRequests(
            @RequestParam(required = false) UUID recordId,
            @RequestParam(required = false) String status,
            Pageable pageable) {
        // ...
    }
    
    @DeleteMapping("/{id}")
    @Operation(summary = "Отменить запрос")
    public ResponseEntity<Void> cancelChangeRequest(@PathVariable UUID id) {
        // ...
    }
}
```

---

### WorkflowInstanceController

```java
@RestController
@RequestMapping("/api/v1/workflow-instances")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Workflow Instances", description = "API для управления экземплярами workflow")
public class WorkflowInstanceController {
    
    private final WorkflowInstanceService workflowInstanceService;
    
    @GetMapping("/pending")
    @Operation(summary = "Получить ожидающие утверждения")
    public ResponseEntity<Page<WorkflowInstanceResponse>> getPendingApprovals(
            @RequestParam(required = false) UUID modelId,
            @RequestParam(required = false) String status,
            Pageable pageable) {
        // ...
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Получить экземпляр по ID")
    public ResponseEntity<WorkflowInstanceResponse> getInstanceById(@PathVariable UUID id) {
        // ...
    }
    
    @GetMapping("/records/{recordId}")
    @Operation(summary = "Получить экземпляры для записи")
    public ResponseEntity<List<WorkflowInstanceResponse>> getInstancesByRecordId(
            @PathVariable UUID recordId) {
        // ...
    }
    
    @PostMapping("/{id}/approve")
    @Operation(summary = "Утвердить изменения")
    public ResponseEntity<ApprovalResponse> approveChanges(
            @PathVariable UUID id,
            @Valid @RequestBody ApprovalRequest request) {
        // ...
    }
    
    @PostMapping("/{id}/reject")
    @Operation(summary = "Отклонить изменения")
    public ResponseEntity<ApprovalResponse> rejectChanges(
            @PathVariable UUID id,
            @Valid @RequestBody RejectionRequest request) {
        // ...
    }
    
    @GetMapping("/records/{recordId}/status")
    @Operation(summary = "Получить статус утверждения")
    public ResponseEntity<WorkflowStatusResponse> getApprovalStatus(@PathVariable UUID recordId) {
        // ...
    }
}
```

---

## DTO Layer

### CreateWorkflowRequest

```java
@Data
public class CreateWorkflowRequest {
    @NotBlank
    @Size(min = 3, max = 255)
    private String name;
    
    @Size(max = 1000)
    private String description;
    
    @NotNull
    private UUID modelId;
    
    @NotEmpty
    @Valid
    private List<WorkflowStepRequest> steps;
}

@Data
public class WorkflowStepRequest {
    @NotNull
    @Min(1)
    private Integer order;
    
    @NotNull
    private UUID roleId;
    
    @NotNull
    private WorkflowStep.ActionType actionType;
    
    private Boolean isRequired = true;
    
    private Boolean canDelegate = false;
}
```

### SubmitChangeRequestRequest

```java
@Data
public class SubmitChangeRequestRequest {
    @NotNull
    private Map<String, Object> changes;
    
    @NotBlank
    @Size(max = 1000)
    private String reason;
}
```

### ApprovalRequest / RejectionRequest

```java
@Data
public class ApprovalRequest {
    @Size(max = 1000)
    private String comment;
}

@Data
public class RejectionRequest {
    @NotBlank
    @Size(max = 1000)
    private String comment;
}
```

---

## Интеграции

### AuditLog Integration

Все действия логируются через `AuditLogService`:
- Создание workflow
- Отправка на утверждение
- Утверждение/отклонение
- Отмена запроса

### Permissions Integration

Используется `PermissionService` для проверки прав:
- При создании workflow (только ADMIN)
- При отправке на утверждение (проверка права UPDATE)
- При утверждении (проверка роли согласующего)

### Notifications Integration (будущая)

Уведомления будут отправляться через `NotificationService`:
- Согласующим о необходимости утверждения
- Инициатору об утверждении/отклонении
- При отмене запроса

---

**Следующий шаг:** SPARC Фаза 4 - Refinement (TDD)
