# Псевдокод: Data Quality система

**Дата создания:** 2026-02-03  
**Статус:** В разработке  
**Связанная спецификация:** `sparc/01-specification/data-quality/data-quality-system.md`

---

## Алгоритм 1: Создание метрики качества данных

**Входные данные:**
```
CreateMetricRequest {
    modelId: UUID
    name: String
    type: MetricType (COMPLETENESS, ACCURACY, CONSISTENCY, TIMELINESS, UNIQUENESS, VALIDITY)
    weight: Decimal (0.0 - 1.0)
    config: Map<String, Object> (JSON конфигурация)
}
```

**Выходные данные:**
```
DataQualityMetric {
    id: UUID
    modelId: UUID
    name: String
    type: MetricType
    weight: Decimal
    config: String (JSON)
    isActive: Boolean
    createdAt: Timestamp
}
```

**Псевдокод:**
```
FUNCTION createMetric(request: CreateMetricRequest) RETURNS DataQualityMetric
    // Валидация входных данных
    IF request.modelId IS NULL THEN
        THROW ValidationException("Model ID is required")
    END IF
    
    IF request.name IS NULL OR request.name.trim().isEmpty() THEN
        THROW ValidationException("Name is required")
    END IF
    
    IF request.name.length() > 255 THEN
        THROW ValidationException("Name must not exceed 255 characters")
    END IF
    
    IF request.type IS NULL THEN
        THROW ValidationException("Type is required")
    END IF
    
    IF request.weight < 0.0 OR request.weight > 1.0 THEN
        THROW ValidationException("Weight must be between 0.0 and 1.0")
    END IF
    
    // Проверка существования модели
    model = modelRepository.findById(request.modelId)
    IF model IS NULL THEN
        THROW ResourceNotFoundException("Model not found: " + request.modelId)
    END IF
    
    // Проверка уникальности имени метрики для модели
    existingMetric = metricRepository.findByModelIdAndName(request.modelId, request.name)
    IF existingMetric IS NOT NULL THEN
        THROW ValidationException("Metric with this name already exists for this model")
    END IF
    
    // Проверка суммы весов метрик для модели
    existingMetrics = metricRepository.findByModelIdAndIsActiveTrue(request.modelId)
    totalWeight = SUM(existingMetrics.weight) + request.weight
    IF totalWeight > 1.0 THEN
        THROW ValidationException("Total weight of metrics cannot exceed 1.0. Current total: " + (totalWeight - request.weight))
    END IF
    
    // Валидация конфигурации в зависимости от типа метрики
    validateMetricConfig(request.type, request.config)
    
    // Создание метрики
    metric = DataQualityMetric {
        id: generateUUID()
        modelId: request.modelId
        name: request.name.trim()
        type: request.type
        weight: request.weight
        config: JSON.stringify(request.config)
        isActive: true
        createdAt: currentTimestamp()
    }
    
    metric = metricRepository.save(metric)
    
    // Логирование
    auditLogService.logAction(
        action: CREATE,
        entityType: DATA_QUALITY_METRIC,
        entityId: metric.id,
        description: "Data quality metric created: " + metric.name,
        modelId: request.modelId
    )
    
    RETURN metric
END FUNCTION

FUNCTION validateMetricConfig(type: MetricType, config: Map<String, Object>)
    SWITCH type
        CASE COMPLETENESS:
            IF config.requiredFields IS NULL OR config.requiredFields.isEmpty() THEN
                THROW ValidationException("requiredFields must be specified for COMPLETENESS metric")
            END IF
        CASE ACCURACY:
            IF config.validationRules IS NULL THEN
                THROW ValidationException("validationRules must be specified for ACCURACY metric")
            END IF
        CASE CONSISTENCY:
            IF config.businessRules IS NULL THEN
                THROW ValidationException("businessRules must be specified for CONSISTENCY metric")
            END IF
        CASE TIMELINESS:
            IF config.maxAgeDays IS NULL THEN
                THROW ValidationException("maxAgeDays must be specified for TIMELINESS metric")
            END IF
        CASE UNIQUENESS:
            IF config.uniqueFields IS NULL OR config.uniqueFields.isEmpty() THEN
                THROW ValidationException("uniqueFields must be specified for UNIQUENESS metric")
            END IF
        CASE VALIDITY:
            IF config.typeConstraints IS NULL THEN
                THROW ValidationException("typeConstraints must be specified for VALIDITY metric")
            END IF
    END SWITCH
END FUNCTION
```

---

## Алгоритм 2: Расчет оценки полноты данных (COMPLETENESS)

**Входные данные:**
```
record: Record
metric: DataQualityMetric (type = COMPLETENESS)
config: {
    requiredFields: List<String>
}
```

**Выходные данные:**
```
score: Decimal (0.0 - 1.0)
```

**Псевдокод:**
```
FUNCTION calculateCompleteness(record: Record, metric: DataQualityMetric) RETURNS Decimal
    config = JSON.parse(metric.config)
    requiredFields = config.requiredFields
    
    IF requiredFields IS NULL OR requiredFields.isEmpty() THEN
        RETURN 0.0
    END IF
    
    recordData = JSON.parse(record.data)
    totalFields = requiredFields.size()
    filledFields = 0
    
    FOR EACH field IN requiredFields DO
        value = recordData.get(field)
        IF value IS NOT NULL AND value.toString().trim() IS NOT EMPTY THEN
            filledFields = filledFields + 1
        END IF
    END FOR
    
    score = filledFields / totalFields
    RETURN score
END FUNCTION
```

---

## Алгоритм 3: Расчет оценки точности данных (ACCURACY)

**Входные данные:**
```
record: Record
metric: DataQualityMetric (type = ACCURACY)
config: {
    validationRules: Map<String, String> // field -> regex pattern
}
```

**Выходные данные:**
```
score: Decimal (0.0 - 1.0)
```

**Псевдокод:**
```
FUNCTION calculateAccuracy(record: Record, metric: DataQualityMetric) RETURNS Decimal
    config = JSON.parse(metric.config)
    validationRules = config.validationRules
    
    IF validationRules IS NULL OR validationRules.isEmpty() THEN
        RETURN 0.0
    END IF
    
    recordData = JSON.parse(record.data)
    totalRules = validationRules.size()
    validFields = 0
    
    FOR EACH (field, pattern) IN validationRules DO
        value = recordData.get(field)
        IF value IS NOT NULL THEN
            IF matchesRegex(value.toString(), pattern) THEN
                validFields = validFields + 1
            END IF
        ELSE
            // Пустое значение считается невалидным для ACCURACY
        END IF
    END FOR
    
    score = validFields / totalRules
    RETURN score
END FUNCTION
```

---

## Алгоритм 4: Расчет оценки консистентности (CONSISTENCY)

**Входные данные:**
```
record: Record
metric: DataQualityMetric (type = CONSISTENCY)
config: {
    businessRules: List<BusinessRule>
}
```

**Выходные данные:**
```
score: Decimal (0.0 - 1.0)
```

**Псевдокод:**
```
FUNCTION calculateConsistency(record: Record, metric: DataQualityMetric) RETURNS Decimal
    config = JSON.parse(metric.config)
    businessRules = config.businessRules
    
    IF businessRules IS NULL OR businessRules.isEmpty() THEN
        RETURN 0.0
    END IF
    
    recordData = JSON.parse(record.data)
    totalRules = businessRules.size()
    satisfiedRules = 0
    
    FOR EACH rule IN businessRules DO
        IF evaluateBusinessRule(recordData, rule) THEN
            satisfiedRules = satisfiedRules + 1
        END IF
    END FOR
    
    score = satisfiedRules / totalRules
    RETURN score
END FUNCTION

FUNCTION evaluateBusinessRule(data: Map<String, Object>, rule: BusinessRule) RETURNS Boolean
    SWITCH rule.type
        CASE "DEPENDENCY":
            // Если поле A заполнено, то поле B должно быть заполнено
            fieldA = data.get(rule.fieldA)
            fieldB = data.get(rule.fieldB)
            IF fieldA IS NOT NULL AND fieldA.toString().trim() IS NOT EMPTY THEN
                RETURN fieldB IS NOT NULL AND fieldB.toString().trim() IS NOT EMPTY
            END IF
            RETURN true
            
        CASE "RANGE":
            // Значение должно быть в диапазоне
            value = data.get(rule.field)
            IF value IS NULL THEN
                RETURN false
            END IF
            numericValue = parseNumber(value)
            RETURN numericValue >= rule.minValue AND numericValue <= rule.maxValue
            
        CASE "ENUM":
            // Значение должно быть из списка допустимых
            value = data.get(rule.field)
            IF value IS NULL THEN
                RETURN false
            END IF
            RETURN rule.allowedValues.contains(value.toString())
            
        CASE "CHRONOLOGICAL":
            // Дата A должна быть раньше даты B
            dateA = parseDate(data.get(rule.fieldA))
            dateB = parseDate(data.get(rule.fieldB))
            IF dateA IS NULL OR dateB IS NULL THEN
                RETURN false
            END IF
            RETURN dateA.before(dateB)
            
        DEFAULT:
            RETURN false
    END SWITCH
END FUNCTION
```

---

## Алгоритм 5: Расчет оценки своевременности (TIMELINESS)

**Входные данные:**
```
record: Record
metric: DataQualityMetric (type = TIMELINESS)
config: {
    maxAgeDays: Integer
    lastUpdateField: String (опционально, по умолчанию "updated_at")
}
```

**Выходные данные:**
```
score: Decimal (0.0 - 1.0)
```

**Псевдокод:**
```
FUNCTION calculateTimeliness(record: Record, metric: DataQualityMetric) RETURNS Decimal
    config = JSON.parse(metric.config)
    maxAgeDays = config.maxAgeDays
    
    IF maxAgeDays IS NULL OR maxAgeDays <= 0 THEN
        RETURN 0.0
    END IF
    
    lastUpdateField = config.lastUpdateField
    IF lastUpdateField IS NULL THEN
        lastUpdateField = "updated_at"
    END IF
    
    recordData = JSON.parse(record.data)
    lastUpdateDate = null
    
    // Попытка получить дату из поля записи
    IF recordData.containsKey(lastUpdateField) THEN
        lastUpdateDate = parseDate(recordData.get(lastUpdateField))
    END IF
    
    // Если не найдено, используем updatedAt записи
    IF lastUpdateDate IS NULL THEN
        lastUpdateDate = record.updatedAt
    END IF
    
    IF lastUpdateDate IS NULL THEN
        RETURN 0.0
    END IF
    
    daysSinceUpdate = daysBetween(lastUpdateDate, currentDate())
    
    IF daysSinceUpdate <= 0 THEN
        RETURN 1.0
    ELSE IF daysSinceUpdate >= maxAgeDays THEN
        RETURN 0.0
    ELSE
        // Линейная деградация: чем ближе к maxAgeDays, тем ниже оценка
        score = 1.0 - (daysSinceUpdate / maxAgeDays)
        RETURN score
    END IF
END FUNCTION
```

---

## Алгоритм 6: Расчет оценки уникальности (UNIQUENESS)

**Входные данные:**
```
record: Record
metric: DataQualityMetric (type = UNIQUENESS)
config: {
    uniqueFields: List<String>
}
```

**Выходные данные:**
```
score: Decimal (0.0 - 1.0)
```

**Псевдокод:**
```
FUNCTION calculateUniqueness(record: Record, metric: DataQualityMetric) RETURNS Decimal
    config = JSON.parse(metric.config)
    uniqueFields = config.uniqueFields
    
    IF uniqueFields IS NULL OR uniqueFields.isEmpty() THEN
        RETURN 0.0
    END IF
    
    recordData = JSON.parse(record.data)
    modelId = record.modelId
    
    // Проверка дубликатов для каждого поля
    totalFields = uniqueFields.size()
    uniqueFieldsCount = 0
    
    FOR EACH field IN uniqueFields DO
        value = recordData.get(field)
        IF value IS NOT NULL AND value.toString().trim() IS NOT EMPTY THEN
            // Поиск других записей с таким же значением
            duplicateCount = recordRepository.countByModelIdAndDataFieldValue(
                modelId, field, value.toString(), record.id
            )
            
            IF duplicateCount == 0 THEN
                uniqueFieldsCount = uniqueFieldsCount + 1
            END IF
        END IF
    END FOR
    
    score = uniqueFieldsCount / totalFields
    RETURN score
END FUNCTION
```

---

## Алгоритм 7: Расчет общей оценки качества для записи

**Входные данные:**
```
recordId: UUID
modelId: UUID
```

**Выходные данные:**
```
DataQualityScore {
    recordId: UUID
    modelId: UUID
    overallScore: Decimal (0.0 - 100.0)
    metricScores: Map<UUID, Decimal> // metricId -> score
    calculatedAt: Timestamp
}
```

**Псевдокод:**
```
FUNCTION calculateQualityScore(recordId: UUID, modelId: UUID) RETURNS DataQualityScore
    // Получение записи
    record = recordRepository.findById(recordId)
    IF record IS NULL THEN
        THROW ResourceNotFoundException("Record not found: " + recordId)
    END IF
    
    // Получение активных метрик для модели
    metrics = metricRepository.findByModelIdAndIsActiveTrue(modelId)
    
    IF metrics IS NULL OR metrics.isEmpty() THEN
        // Если нет метрик, создаем оценку с нулевым значением
        RETURN createEmptyScore(recordId, modelId)
    END IF
    
    metricScores = new Map<UUID, Decimal>()
    weightedSum = 0.0
    
    // Расчет оценки для каждой метрики
    FOR EACH metric IN metrics DO
        score = 0.0
        
        SWITCH metric.type
            CASE COMPLETENESS:
                score = calculateCompleteness(record, metric)
            CASE ACCURACY:
                score = calculateAccuracy(record, metric)
            CASE CONSISTENCY:
                score = calculateConsistency(record, metric)
            CASE TIMELINESS:
                score = calculateTimeliness(record, metric)
            CASE UNIQUENESS:
                score = calculateUniqueness(record, metric)
            CASE VALIDITY:
                score = calculateValidity(record, metric)
        END SWITCH
        
        metricScores.put(metric.id, score)
        weightedSum = weightedSum + (score * metric.weight)
    END FOR
    
    // Общая оценка в процентах (0-100)
    overallScore = weightedSum * 100.0
    
    // Сохранение или обновление оценки
    existingScore = qualityScoreRepository.findByRecordId(recordId)
    
    IF existingScore IS NOT NULL THEN
        existingScore.overallScore = overallScore
        existingScore.metricScores = JSON.stringify(metricScores)
        existingScore.calculatedAt = currentTimestamp()
        qualityScore = qualityScoreRepository.save(existingScore)
    ELSE
        qualityScore = DataQualityScore {
            id: generateUUID()
            recordId: recordId
            modelId: modelId
            overallScore: overallScore
            metricScores: JSON.stringify(metricScores)
            calculatedAt: currentTimestamp()
        }
        qualityScore = qualityScoreRepository.save(qualityScore)
    END IF
    
    // Проверка порога качества и отправка уведомлений
    IF overallScore < 70.0 THEN
        notifyDataStewardsAboutLowQuality(modelId, recordId, overallScore)
    END IF
    
    RETURN qualityScore
END FUNCTION

FUNCTION createEmptyScore(recordId: UUID, modelId: UUID) RETURNS DataQualityScore
    qualityScore = DataQualityScore {
        id: generateUUID()
        recordId: recordId
        modelId: modelId
        overallScore: 0.0
        metricScores: "{}"
        calculatedAt: currentTimestamp()
    }
    RETURN qualityScoreRepository.save(qualityScore)
END FUNCTION
```

---

## Алгоритм 8: Массовый расчет оценок качества для модели

**Входные данные:**
```
modelId: UUID
batchSize: Integer (по умолчанию 100)
```

**Выходные данные:**
```
CalculationResult {
    totalRecords: Integer
    calculatedCount: Integer
    errors: List<String>
}
```

**Псевдокод:**
```
FUNCTION calculateQualityScoresForModel(modelId: UUID, batchSize: Integer) RETURNS CalculationResult
    // Получение всех записей модели
    records = recordRepository.findByModelId(modelId)
    totalRecords = records.size()
    calculatedCount = 0
    errors = new List<String>()
    
    // Обработка батчами для оптимизации
    FOR i = 0 TO totalRecords STEP batchSize DO
        batch = records.subList(i, min(i + batchSize, totalRecords))
        
        FOR EACH record IN batch DO
            TRY
                calculateQualityScore(record.id, modelId)
                calculatedCount = calculatedCount + 1
            CATCH Exception e
                errors.add("Error calculating score for record " + record.id + ": " + e.message)
                log.error("Failed to calculate quality score", e)
            END TRY
        END FOR
    END FOR
    
    RETURN CalculationResult {
        totalRecords: totalRecords
        calculatedCount: calculatedCount
        errors: errors
    }
END FUNCTION
```

---

## Алгоритм 9: Назначение Data Steward

**Входные данные:**
```
AssignStewardRequest {
    userId: UUID
    modelId: UUID
    businessUnitId: UUID (опционально)
}
```

**Выходные данные:**
```
DataSteward {
    id: UUID
    userId: UUID
    modelId: UUID
    businessUnitId: UUID
    assignedAt: Timestamp
    assignedBy: UUID
}
```

**Псевдокод:**
```
FUNCTION assignDataSteward(request: AssignStewardRequest) RETURNS DataSteward
    // Валидация
    IF request.userId IS NULL THEN
        THROW ValidationException("User ID is required")
    END IF
    
    IF request.modelId IS NULL THEN
        THROW ValidationException("Model ID is required")
    END IF
    
    // Проверка существования пользователя
    user = userRepository.findById(request.userId)
    IF user IS NULL THEN
        THROW ResourceNotFoundException("User not found: " + request.userId)
    END IF
    
    // Проверка существования модели
    model = modelRepository.findById(request.modelId)
    IF model IS NULL THEN
        THROW ResourceNotFoundException("Model not found: " + request.modelId)
    END IF
    
    // Проверка, не назначен ли уже этот пользователь
    existing = stewardRepository.findByUserIdAndModelId(request.userId, request.modelId)
    IF existing IS NOT NULL THEN
        THROW ValidationException("User is already assigned as Data Steward for this model")
    END IF
    
    // Получение текущего пользователя
    currentUserId = SecurityUtils.getCurrentUserId()
    
    // Создание назначения
    steward = DataSteward {
        id: generateUUID()
        userId: request.userId
        modelId: request.modelId
        businessUnitId: request.businessUnitId
        assignedAt: currentTimestamp()
        assignedBy: currentUserId
    }
    
    steward = stewardRepository.save(steward)
    
    // Логирование
    auditLogService.logAction(
        action: CREATE,
        entityType: DATA_STEWARD,
        entityId: steward.id,
        description: "Data Steward assigned: " + user.username,
        modelId: request.modelId
    )
    
    RETURN steward
END FUNCTION
```

---

## Алгоритм 10: Уведомление Data Stewards о низком качестве данных

**Входные данные:**
```
modelId: UUID
recordId: UUID
overallScore: Decimal
```

**Псевдокод:**
```
FUNCTION notifyDataStewardsAboutLowQuality(modelId: UUID, recordId: UUID, overallScore: Decimal)
    // Получение всех Data Stewards для модели
    stewards = stewardRepository.findByModelId(modelId)
    
    IF stewards IS NULL OR stewards.isEmpty() THEN
        RETURN // Нет назначенных Data Stewards
    END IF
    
    record = recordRepository.findById(recordId)
    recordName = extractRecordName(record)
    
    // Создание уведомления для каждого Data Steward
    FOR EACH steward IN stewards DO
        notificationService.createNotification(
            userId: steward.userId
            type: DATA_QUALITY_ISSUE
            title: "Low data quality detected: " + recordName
            message: "Record has quality score of " + overallScore + "%. Please review and improve."
            metadata: {
                modelId: modelId.toString()
                recordId: recordId.toString()
                overallScore: overallScore
            }
        )
    END FOR
END FUNCTION
```

---

## Алгоритм 11: Создание плана улучшения качества

**Входные данные:**
```
CreateImprovementPlanRequest {
    modelId: UUID
    name: String
    description: String
    tasks: List<TaskRequest> {
        description: String
        assignedTo: UUID
        dueDate: Date
    }
}
```

**Выходные данные:**
```
QualityImprovementPlan {
    id: UUID
    modelId: UUID
    name: String
    description: String
    status: PlanStatus (DRAFT, ACTIVE, COMPLETED, CANCELLED)
    tasks: List<QualityImprovementTask>
    createdAt: Timestamp
}
```

**Псевдокод:**
```
FUNCTION createImprovementPlan(request: CreateImprovementPlanRequest) RETURNS QualityImprovementPlan
    // Валидация
    IF request.modelId IS NULL THEN
        THROW ValidationException("Model ID is required")
    END IF
    
    IF request.name IS NULL OR request.name.trim().isEmpty() THEN
        THROW ValidationException("Name is required")
    END IF
    
    IF request.tasks IS NULL OR request.tasks.isEmpty() THEN
        THROW ValidationException("At least one task is required")
    END IF
    
    // Проверка существования модели
    model = modelRepository.findById(request.modelId)
    IF model IS NULL THEN
        THROW ResourceNotFoundException("Model not found: " + request.modelId)
    END IF
    
    // Проверка уникальности имени плана
    existing = planRepository.findByModelIdAndName(request.modelId, request.name)
    IF existing IS NOT NULL THEN
        THROW ValidationException("Plan with this name already exists for this model")
    END IF
    
    currentUserId = SecurityUtils.getCurrentUserId()
    
    // Создание плана
    plan = QualityImprovementPlan {
        id: generateUUID()
        modelId: request.modelId
        name: request.name.trim()
        description: request.description
        status: DRAFT
        createdBy: currentUserId
        createdAt: currentTimestamp()
        updatedAt: currentTimestamp()
    }
    
    plan = planRepository.save(plan)
    
    // Создание задач
    tasks = new List<QualityImprovementTask>()
    FOR EACH taskRequest IN request.tasks DO
        task = QualityImprovementTask {
            id: generateUUID()
            planId: plan.id
            description: taskRequest.description
            status: PENDING
            assignedTo: taskRequest.assignedTo
            dueDate: taskRequest.dueDate
            createdAt: currentTimestamp()
            updatedAt: currentTimestamp()
        }
        task = taskRepository.save(task)
        tasks.add(task)
    END FOR
    
    plan.tasks = tasks
    
    // Логирование
    auditLogService.logAction(
        action: CREATE,
        entityType: QUALITY_IMPROVEMENT_PLAN,
        entityId: plan.id,
        description: "Quality improvement plan created: " + plan.name,
        modelId: request.modelId
    )
    
    RETURN plan
END FUNCTION
```

---

## Алгоритм 12: Получение отчета о качестве данных модели

**Входные данные:**
```
modelId: UUID
dateFrom: Date (опционально)
dateTo: Date (опционально)
```

**Выходные данные:**
```
QualityReport {
    modelId: UUID
    averageScore: Decimal
    totalRecords: Integer
    recordsByScoreRange: Map<String, Integer>
    topIssues: List<QualityIssue>
    trends: List<QualityTrend>
}
```

**Псевдокод:**
```
FUNCTION getQualityReport(modelId: UUID, dateFrom: Date, dateTo: Date) RETURNS QualityReport
    // Получение всех оценок для модели
    IF dateFrom IS NOT NULL AND dateTo IS NOT NULL THEN
        scores = qualityScoreRepository.findByModelIdAndCalculatedAtBetween(
            modelId, dateFrom, dateTo
        )
    ELSE
        scores = qualityScoreRepository.findByModelId(modelId)
    END IF
    
    IF scores IS NULL OR scores.isEmpty() THEN
        RETURN createEmptyReport(modelId)
    END IF
    
    totalRecords = scores.size()
    totalScore = 0.0
    
    // Распределение по диапазонам
    range90_100 = 0
    range80_89 = 0
    range70_79 = 0
    range0_69 = 0
    
    FOR EACH score IN scores DO
        totalScore = totalScore + score.overallScore
        
        IF score.overallScore >= 90.0 THEN
            range90_100 = range90_100 + 1
        ELSE IF score.overallScore >= 80.0 THEN
            range80_89 = range80_89 + 1
        ELSE IF score.overallScore >= 70.0 THEN
            range70_79 = range70_79 + 1
        ELSE
            range0_69 = range0_69 + 1
        END IF
    END FOR
    
    averageScore = totalScore / totalRecords
    
    // Определение топ проблем
    topIssues = identifyTopIssues(modelId, scores)
    
    // Расчет трендов (если есть исторические данные)
    trends = calculateTrends(modelId, dateFrom, dateTo)
    
    RETURN QualityReport {
        modelId: modelId
        averageScore: averageScore
        totalRecords: totalRecords
        recordsByScoreRange: {
            "90-100": range90_100
            "80-89": range80_89
            "70-79": range70_79
            "0-69": range0_69
        }
        topIssues: topIssues
        trends: trends
    }
END FUNCTION

FUNCTION identifyTopIssues(modelId: UUID, scores: List<DataQualityScore>) RETURNS List<QualityIssue>
    // Получение всех метрик модели
    metrics = metricRepository.findByModelIdAndIsActiveTrue(modelId)
    
    issues = new List<QualityIssue>()
    
    FOR EACH metric IN metrics DO
        totalScoreForMetric = 0.0
        recordsWithMetric = 0
        
        FOR EACH score IN scores DO
            metricScores = JSON.parse(score.metricScores)
            IF metricScores.containsKey(metric.id) THEN
                totalScoreForMetric = totalScoreForMetric + metricScores.get(metric.id)
                recordsWithMetric = recordsWithMetric + 1
            END IF
        END FOR
        
        IF recordsWithMetric > 0 THEN
            averageMetricScore = (totalScoreForMetric / recordsWithMetric) * 100.0
            
            // Если средняя оценка метрики < 70, это проблема
            IF averageMetricScore < 70.0 THEN
                issues.add(QualityIssue {
                    metricId: metric.id
                    metricName: metric.name
                    affectedRecords: recordsWithMetric
                    averageScore: averageMetricScore
                })
            END IF
        END IF
    END FOR
    
    // Сортировка по количеству затронутых записей
    issues.sortByDescending(issue -> issue.affectedRecords)
    
    RETURN issues.take(10) // Топ 10 проблем
END FUNCTION
```

---

**Версия:** 1.0  
**Дата:** 2026-02-03
