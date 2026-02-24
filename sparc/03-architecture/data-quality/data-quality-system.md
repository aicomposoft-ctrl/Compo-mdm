# Архитектура: Data Quality система

**Дата создания:** 2026-02-03  
**Статус:** В разработке  
**Связанная спецификация:** `sparc/01-specification/data-quality/data-quality-system.md`  
**Связанный псевдокод:** `sparc/02-pseudocode/data-quality/data-quality-system.md`

---

## Database Layer

### Таблица: data_quality_metrics

```sql
CREATE TABLE data_quality_metrics (
    id UUID PRIMARY KEY,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL,
    weight DECIMAL(3,2) NOT NULL DEFAULT 0.0,
    config TEXT NOT NULL, -- JSON с конфигурацией метрики
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT data_quality_metrics_model_name_unique UNIQUE (model_id, name),
    CONSTRAINT data_quality_metrics_weight_check CHECK (weight >= 0.0 AND weight <= 1.0),
    CONSTRAINT data_quality_metrics_type_check CHECK (type IN (
        'COMPLETENESS', 'ACCURACY', 'CONSISTENCY', 'TIMELINESS', 'UNIQUENESS', 'VALIDITY'
    ))
);

CREATE INDEX idx_dq_metrics_model ON data_quality_metrics(model_id);
CREATE INDEX idx_dq_metrics_type ON data_quality_metrics(type);
CREATE INDEX idx_dq_metrics_active ON data_quality_metrics(model_id, is_active);
```

**Описание:**
- Хранит метрики качества данных для моделей
- `config` хранится как JSON строка (TEXT для H2, JSONB для PostgreSQL)
- `weight` - вес метрики в общей оценке (0.0 - 1.0)
- Каскадное удаление при удалении модели

---

### Таблица: data_quality_scores

```sql
CREATE TABLE data_quality_scores (
    id UUID PRIMARY KEY,
    record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    overall_score DECIMAL(5,2) NOT NULL, -- 0.00 - 100.00
    metric_scores TEXT NOT NULL, -- JSON: {metricId: score}
    calculated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT data_quality_scores_record_unique UNIQUE (record_id),
    CONSTRAINT data_quality_scores_overall_check CHECK (overall_score >= 0.0 AND overall_score <= 100.0)
);

CREATE INDEX idx_dq_scores_record ON data_quality_scores(record_id);
CREATE INDEX idx_dq_scores_model ON data_quality_scores(model_id);
CREATE INDEX idx_dq_scores_calculated ON data_quality_scores(calculated_at DESC);
CREATE INDEX idx_dq_scores_overall ON data_quality_scores(model_id, overall_score);
```

**Описание:**
- Хранит оценки качества для каждой записи
- `overall_score` - общая оценка в процентах (0-100)
- `metric_scores` - JSON объект с оценками по каждой метрике
- Одна запись = одна оценка (UNIQUE constraint)

---

### Таблица: data_stewards

```sql
CREATE TABLE data_stewards (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    business_unit_id UUID, -- Опционально, для будущей интеграции
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    assigned_by UUID REFERENCES users(id),
    CONSTRAINT data_stewards_user_model_unique UNIQUE (user_id, model_id)
);

CREATE INDEX idx_data_stewards_user ON data_stewards(user_id);
CREATE INDEX idx_data_stewards_model ON data_stewards(model_id);
```

**Описание:**
- Назначение Data Stewards для моделей
- Один пользователь может быть Data Steward для нескольких моделей
- Одна модель может иметь несколько Data Stewards

---

### Таблица: quality_improvement_plans

```sql
CREATE TABLE quality_improvement_plans (
    id UUID PRIMARY KEY,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT quality_plans_model_name_unique UNIQUE (model_id, name),
    CONSTRAINT quality_plans_status_check CHECK (status IN ('DRAFT', 'ACTIVE', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_quality_plans_model ON quality_improvement_plans(model_id);
CREATE INDEX idx_quality_plans_status ON quality_improvement_plans(status);
CREATE INDEX idx_quality_plans_created_by ON quality_improvement_plans(created_by);
```

**Описание:**
- Планы улучшения качества данных
- Статусы: DRAFT, ACTIVE, COMPLETED, CANCELLED

---

### Таблица: quality_improvement_tasks

```sql
CREATE TABLE quality_improvement_tasks (
    id UUID PRIMARY KEY,
    plan_id UUID NOT NULL REFERENCES quality_improvement_plans(id) ON DELETE CASCADE,
    description TEXT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    assigned_to UUID REFERENCES users(id),
    due_date DATE,
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT quality_tasks_status_check CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_quality_tasks_plan ON quality_improvement_tasks(plan_id);
CREATE INDEX idx_quality_tasks_assigned ON quality_improvement_tasks(assigned_to);
CREATE INDEX idx_quality_tasks_status ON quality_improvement_tasks(status);
CREATE INDEX idx_quality_tasks_due_date ON quality_improvement_tasks(due_date);
```

**Описание:**
- Задачи в рамках планов улучшения качества
- Статусы: PENDING, IN_PROGRESS, COMPLETED, CANCELLED

---

## Entity Layer

### DataQualityMetric Entity

```java
@Entity
@Table(name = "data_quality_metrics", indexes = {
    @Index(name = "idx_dq_metrics_model", columnList = "model_id"),
    @Index(name = "idx_dq_metrics_type", columnList = "type"),
    @Index(name = "idx_dq_metrics_active", columnList = "model_id, is_active")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataQualityMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private Model model;

    @Column(nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private Type type;

    @Column(nullable = false, precision = 3, scale = 2)
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "1.0")
    private BigDecimal weight;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String config; // JSON string

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public enum Type {
        COMPLETENESS,
        ACCURACY,
        CONSISTENCY,
        TIMELINESS,
        UNIQUENESS,
        VALIDITY
    }
}
```

---

### DataQualityScore Entity

```java
@Entity
@Table(name = "data_quality_scores", indexes = {
    @Index(name = "idx_dq_scores_record", columnList = "record_id"),
    @Index(name = "idx_dq_scores_model", columnList = "model_id"),
    @Index(name = "idx_dq_scores_calculated", columnList = "calculated_at"),
    @Index(name = "idx_dq_scores_overall", columnList = "model_id, overall_score")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataQualityScore {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "record_id", nullable = false, unique = true)
    private Record record;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private Model model;

    @Column(name = "overall_score", nullable = false, precision = 5, scale = 2)
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "100.0")
    private BigDecimal overallScore;

    @Column(name = "metric_scores", nullable = false, columnDefinition = "TEXT")
    private String metricScores; // JSON: {metricId: score}

    @CreationTimestamp
    @Column(name = "calculated_at", nullable = false, updatable = false)
    private LocalDateTime calculatedAt;
}
```

---

### DataSteward Entity

```java
@Entity
@Table(name = "data_stewards", indexes = {
    @Index(name = "idx_data_stewards_user", columnList = "user_id"),
    @Index(name = "idx_data_stewards_model", columnList = "model_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataSteward {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private Model model;

    @Column(name = "business_unit_id")
    private UUID businessUnitId;

    @CreationTimestamp
    @Column(name = "assigned_at", nullable = false, updatable = false)
    private LocalDateTime assignedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_by")
    private User assignedBy;
}
```

---

### QualityImprovementPlan Entity

```java
@Entity
@Table(name = "quality_improvement_plans", indexes = {
    @Index(name = "idx_quality_plans_model", columnList = "model_id"),
    @Index(name = "idx_quality_plans_status", columnList = "status"),
    @Index(name = "idx_quality_plans_created_by", columnList = "created_by")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QualityImprovementPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private Model model;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Builder.Default
    private Status status = Status.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<QualityImprovementTask> tasks;

    public enum Status {
        DRAFT, ACTIVE, COMPLETED, CANCELLED
    }
}
```

---

### QualityImprovementTask Entity

```java
@Entity
@Table(name = "quality_improvement_tasks", indexes = {
    @Index(name = "idx_quality_tasks_plan", columnList = "plan_id"),
    @Index(name = "idx_quality_tasks_assigned", columnList = "assigned_to"),
    @Index(name = "idx_quality_tasks_status", columnList = "status"),
    @Index(name = "idx_quality_tasks_due_date", columnList = "due_date")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QualityImprovementTask {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private QualityImprovementPlan plan;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Builder.Default
    private Status status = Status.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public enum Status {
        PENDING, IN_PROGRESS, COMPLETED, CANCELLED
    }
}
```

---

## Repository Layer

### DataQualityMetricRepository

```java
@Repository
public interface DataQualityMetricRepository extends JpaRepository<DataQualityMetric, UUID> {
    
    @Query("SELECT m FROM DataQualityMetric m WHERE m.model.id = :modelId AND m.isActive = true")
    List<DataQualityMetric> findByModelIdAndIsActiveTrue(@Param("modelId") UUID modelId);
    
    @Query("SELECT m FROM DataQualityMetric m WHERE m.model.id = :modelId")
    List<DataQualityMetric> findByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT m FROM DataQualityMetric m WHERE m.model.id = :modelId AND m.name = :name")
    Optional<DataQualityMetric> findByModelIdAndName(@Param("modelId") UUID modelId, @Param("name") String name);
    
    @Query("SELECT SUM(m.weight) FROM DataQualityMetric m WHERE m.model.id = :modelId AND m.isActive = true")
    BigDecimal getTotalWeightByModelId(@Param("modelId") UUID modelId);
}
```

---

### DataQualityScoreRepository

```java
@Repository
public interface DataQualityScoreRepository extends JpaRepository<DataQualityScore, UUID> {
    
    @Query("SELECT s FROM DataQualityScore s WHERE s.record.id = :recordId")
    Optional<DataQualityScore> findByRecordId(@Param("recordId") UUID recordId);
    
    @Query("SELECT s FROM DataQualityScore s WHERE s.model.id = :modelId")
    List<DataQualityScore> findByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT s FROM DataQualityScore s WHERE s.model.id = :modelId " +
           "AND s.calculatedAt BETWEEN :dateFrom AND :dateTo")
    List<DataQualityScore> findByModelIdAndCalculatedAtBetween(
        @Param("modelId") UUID modelId,
        @Param("dateFrom") LocalDateTime dateFrom,
        @Param("dateTo") LocalDateTime dateTo
    );
    
    @Query("SELECT AVG(s.overallScore) FROM DataQualityScore s WHERE s.model.id = :modelId")
    BigDecimal getAverageScoreByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT COUNT(s) FROM DataQualityScore s WHERE s.model.id = :modelId " +
           "AND s.overallScore < :threshold")
    long countLowQualityRecords(@Param("modelId") UUID modelId, @Param("threshold") BigDecimal threshold);
}
```

---

### DataStewardRepository

```java
@Repository
public interface DataStewardRepository extends JpaRepository<DataSteward, UUID> {
    
    @Query("SELECT s FROM DataSteward s WHERE s.model.id = :modelId")
    List<DataSteward> findByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT s FROM DataSteward s WHERE s.user.id = :userId")
    List<DataSteward> findByUserId(@Param("userId") UUID userId);
    
    @Query("SELECT s FROM DataSteward s WHERE s.user.id = :userId AND s.model.id = :modelId")
    Optional<DataSteward> findByUserIdAndModelId(@Param("userId") UUID userId, @Param("modelId") UUID modelId);
}
```

---

### QualityImprovementPlanRepository

```java
@Repository
public interface QualityImprovementPlanRepository extends JpaRepository<QualityImprovementPlan, UUID> {
    
    @Query("SELECT p FROM QualityImprovementPlan p WHERE p.model.id = :modelId")
    List<QualityImprovementPlan> findByModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT p FROM QualityImprovementPlan p WHERE p.model.id = :modelId AND p.name = :name")
    Optional<QualityImprovementPlan> findByModelIdAndName(@Param("modelId") UUID modelId, @Param("name") String name);
    
    @Query("SELECT p FROM QualityImprovementPlan p WHERE p.status = :status")
    List<QualityImprovementPlan> findByStatus(@Param("status") QualityImprovementPlan.Status status);
}
```

---

### QualityImprovementTaskRepository

```java
@Repository
public interface QualityImprovementTaskRepository extends JpaRepository<QualityImprovementTask, UUID> {
    
    @Query("SELECT t FROM QualityImprovementTask t WHERE t.plan.id = :planId")
    List<QualityImprovementTask> findByPlanId(@Param("planId") UUID planId);
    
    @Query("SELECT t FROM QualityImprovementTask t WHERE t.assignedTo.id = :userId")
    List<QualityImprovementTask> findByAssignedTo(@Param("userId") UUID userId);
    
    @Query("SELECT t FROM QualityImprovementTask t WHERE t.status = :status")
    List<QualityImprovementTask> findByStatus(@Param("status") QualityImprovementTask.Status status);
    
    @Query("SELECT t FROM QualityImprovementTask t WHERE t.dueDate < :date AND t.status NOT IN ('COMPLETED', 'CANCELLED')")
    List<QualityImprovementTask> findOverdueTasks(@Param("date") LocalDate date);
}
```

---

## Service Layer

### DataQualityService

```java
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class DataQualityService {

    private final DataQualityMetricRepository metricRepository;
    private final DataQualityScoreRepository scoreRepository;
    private final RecordRepository recordRepository;
    private final ModelRepository modelRepository;
    private final ObjectMapper objectMapper;

    public DataQualityMetric createMetric(CreateMetricRequest request) {
        // Реализация согласно псевдокоду Алгоритм 1
    }

    public DataQualityScore calculateQualityScore(UUID recordId, UUID modelId) {
        // Реализация согласно псевдокоду Алгоритм 7
    }

    public CalculationResult calculateQualityScoresForModel(UUID modelId, int batchSize) {
        // Реализация согласно псевдокоду Алгоритм 8
    }

    private BigDecimal calculateCompleteness(Record record, DataQualityMetric metric) {
        // Реализация согласно псевдокоду Алгоритм 2
    }

    private BigDecimal calculateAccuracy(Record record, DataQualityMetric metric) {
        // Реализация согласно псевдокоду Алгоритм 3
    }

    private BigDecimal calculateConsistency(Record record, DataQualityMetric metric) {
        // Реализация согласно псевдокоду Алгоритм 4
    }

    private BigDecimal calculateTimeliness(Record record, DataQualityMetric metric) {
        // Реализация согласно псевдокоду Алгоритм 5
    }

    private BigDecimal calculateUniqueness(Record record, DataQualityMetric metric) {
        // Реализация согласно псевдокоду Алгоритм 6
    }

    private BigDecimal calculateValidity(Record record, DataQualityMetric metric) {
        // Аналогично другим метрикам
    }
}
```

---

### DataStewardService

```java
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class DataStewardService {

    private final DataStewardRepository stewardRepository;
    private final UserRepository userRepository;
    private final ModelRepository modelRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public DataSteward assignSteward(AssignStewardRequest request) {
        // Реализация согласно псевдокоду Алгоритм 9
    }

    public void notifyAboutLowQuality(UUID modelId, UUID recordId, BigDecimal overallScore) {
        // Реализация согласно псевдокоду Алгоритм 10
    }
}
```

---

### QualityImprovementPlanService

```java
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class QualityImprovementPlanService {

    private final QualityImprovementPlanRepository planRepository;
    private final QualityImprovementTaskRepository taskRepository;
    private final ModelRepository modelRepository;
    private final AuditLogService auditLogService;

    public QualityImprovementPlan createPlan(CreateImprovementPlanRequest request) {
        // Реализация согласно псевдокоду Алгоритм 11
    }

    public QualityReport getQualityReport(UUID modelId, LocalDate dateFrom, LocalDate dateTo) {
        // Реализация согласно псевдокоду Алгоритм 12
    }
}
```

---

## Controller Layer

### DataQualityController

```java
@RestController
@RequestMapping("/api/v1/data-quality")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Data Quality", description = "API для управления качеством данных")
public class DataQualityController {

    private final DataQualityService dataQualityService;
    private final DataStewardService dataStewardService;
    private final QualityImprovementPlanService planService;

    @PostMapping("/metrics")
    @Operation(summary = "Создать метрику качества данных")
    @PreAuthorize("hasPermission('MODEL', 'UPDATE')")
    public ResponseEntity<DataQualityMetricResponse> createMetric(
            @Valid @RequestBody CreateMetricRequest request) {
        // Создание метрики
    }

    @GetMapping("/metrics/models/{modelId}")
    @Operation(summary = "Получить список метрик для модели")
    @PreAuthorize("hasPermission(#modelId, 'MODEL', 'READ')")
    public ResponseEntity<List<DataQualityMetricResponse>> getMetrics(
            @PathVariable UUID modelId) {
        // Получение метрик
    }

    @PostMapping("/scores/calculate")
    @Operation(summary = "Рассчитать оценки качества")
    @PreAuthorize("hasPermission('MODEL', 'READ')")
    public ResponseEntity<CalculationResultResponse> calculateScores(
            @Valid @RequestBody CalculateScoresRequest request) {
        // Расчет оценок
    }

    @GetMapping("/scores/records/{recordId}")
    @Operation(summary = "Получить оценку качества для записи")
    @PreAuthorize("hasPermission(#recordId, 'RECORD', 'READ')")
    public ResponseEntity<DataQualityScoreResponse> getScore(@PathVariable UUID recordId) {
        // Получение оценки
    }

    @GetMapping("/reports/models/{modelId}")
    @Operation(summary = "Получить отчет о качестве данных модели")
    @PreAuthorize("hasPermission(#modelId, 'MODEL', 'READ')")
    public ResponseEntity<QualityReportResponse> getReport(
            @PathVariable UUID modelId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        // Получение отчета
    }

    @PostMapping("/stewards")
    @Operation(summary = "Назначить Data Steward")
    @PreAuthorize("hasPermission('MODEL', 'UPDATE')")
    public ResponseEntity<DataStewardResponse> assignSteward(
            @Valid @RequestBody AssignStewardRequest request) {
        // Назначение Data Steward
    }

    @PostMapping("/improvement-plans")
    @Operation(summary = "Создать план улучшения качества")
    @PreAuthorize("hasPermission('MODEL', 'UPDATE')")
    public ResponseEntity<QualityImprovementPlanResponse> createPlan(
            @Valid @RequestBody CreateImprovementPlanRequest request) {
        // Создание плана
    }
}
```

---

## DTO Layer

### CreateMetricRequest

```java
@Data
public class CreateMetricRequest {
    
    @NotNull(message = "Model ID is required")
    private UUID modelId;
    
    @NotBlank(message = "Name is required")
    @Size(min = 1, max = 255, message = "Name must be between 1 and 255 characters")
    private String name;
    
    @NotNull(message = "Type is required")
    private DataQualityMetric.Type type;
    
    @NotNull(message = "Weight is required")
    @DecimalMin(value = "0.0", message = "Weight must be >= 0.0")
    @DecimalMax(value = "1.0", message = "Weight must be <= 1.0")
    private BigDecimal weight;
    
    @NotNull(message = "Config is required")
    private Map<String, Object> config;
}
```

### DataQualityMetricResponse

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataQualityMetricResponse {
    private UUID id;
    private UUID modelId;
    private String name;
    private DataQualityMetric.Type type;
    private BigDecimal weight;
    private Map<String, Object> config;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

### DataQualityScoreResponse

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DataQualityScoreResponse {
    private UUID recordId;
    private UUID modelId;
    private BigDecimal overallScore;
    private Map<UUID, BigDecimal> metricScores;
    private LocalDateTime calculatedAt;
}
```

### QualityReportResponse

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QualityReportResponse {
    private UUID modelId;
    private BigDecimal averageScore;
    private Long totalRecords;
    private Map<String, Long> recordsByScoreRange;
    private List<QualityIssueResponse> topIssues;
    private List<QualityTrendResponse> trends;
}
```

---

## Интеграции

### RecordService
- Автоматический расчет оценок при создании/обновлении записей
- Вызов `dataQualityService.calculateQualityScore()` после сохранения записи

### NotificationService
- Уведомления Data Stewards о проблемах качества
- Уведомления о просроченных задачах улучшения

### Scheduled Tasks
- Ежедневный пересчет оценок для всех записей моделей
- Проверка просроченных задач улучшения качества

---

**Версия:** 1.0  
**Дата:** 2026-02-03
