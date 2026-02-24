# Псевдокод: Визуальное создание связей между записями

**Версия:** 1.0  
**Дата:** 2026-02-03  
**Статус:** Draft

---

## Алгоритм 1: Создание связи между записями

**Входные данные:**
```
CreateRelationshipRequest {
    sourceRecordId: UUID
    targetRecordId: UUID
    relationshipTypeId: UUID
    direction: Direction (FORWARD, REVERSE, BIDIRECTIONAL)
    metadata: Map<String, Object> (опционально)
}
```

**Выходные данные:**
```
RelationshipResponse {
    id: UUID
    sourceRecordId: UUID
    targetRecordId: UUID
    relationshipType: RelationshipTypeResponse
    direction: Direction
    metadata: Map<String, Object>
    createdAt: DateTime
    createdBy: UserResponse
}
```

**Псевдокод:**
```
FUNCTION createRelationship(request: CreateRelationshipRequest) RETURNS RelationshipResponse
    // 1. Валидация входных данных
    IF request.sourceRecordId IS NULL THEN
        THROW ValidationException("Source record ID is required")
    END IF
    
    IF request.targetRecordId IS NULL THEN
        THROW ValidationException("Target record ID is required")
    END IF
    
    IF request.relationshipTypeId IS NULL THEN
        THROW ValidationException("Relationship type ID is required")
    END IF
    
    IF request.sourceRecordId == request.targetRecordId THEN
        THROW ValidationException("Source and target records cannot be the same")
    END IF
    
    // 2. Получение записей
    sourceRecord = recordRepository.findById(request.sourceRecordId)
    IF sourceRecord IS NULL THEN
        THROW ResourceNotFoundException("Source record not found: " + request.sourceRecordId)
    END IF
    
    targetRecord = recordRepository.findById(request.targetRecordId)
    IF targetRecord IS NULL THEN
        THROW ResourceNotFoundException("Target record not found: " + request.targetRecordId)
    END IF
    
    // 3. Получение типа связи
    relationshipType = relationshipTypeRepository.findById(request.relationshipTypeId)
    IF relationshipType IS NULL THEN
        THROW ResourceNotFoundException("Relationship type not found: " + request.relationshipTypeId)
    END IF
    
    IF relationshipType.isActive == FALSE THEN
        THROW ValidationException("Relationship type is not active")
    END IF
    
    // 4. Проверка прав доступа
    currentUserId = SecurityUtils.getCurrentUserId()
    IF NOT permissionService.checkPermission(currentUserId, RELATIONSHIP, CREATE) THEN
        THROW AccessDeniedException("User does not have permission to create relationships")
    END IF
    
    // 5. Проверка правил моделей
    modelRule = modelRelationshipRuleRepository.findBySourceAndTarget(
        sourceRecord.modelId, 
        targetRecord.modelId, 
        request.relationshipTypeId
    )
    
    IF modelRule IS NOT NULL AND modelRule.allowed == FALSE THEN
        THROW ValidationException("Relationship between these models is not allowed")
    END IF
    
    // 6. Проверка ограничений на количество связей
    IF modelRule IS NOT NULL AND modelRule.maxConnections IS NOT NULL THEN
        currentConnections = relationshipRepository.countBySourceAndType(
            request.sourceRecordId, 
            request.relationshipTypeId
        )
        IF currentConnections >= modelRule.maxConnections THEN
            THROW ValidationException("Maximum number of connections reached")
        END IF
    END IF
    
    // 7. Проверка циклических зависимостей (для иерархических связей)
    IF relationshipType.cardinality == ONE_TO_MANY OR relationshipType.cardinality == MANY_TO_MANY THEN
        IF hasCycle(sourceRecord, targetRecord, relationshipType) THEN
            THROW ValidationException("Creating this relationship would create a cycle")
        END IF
    END IF
    
    // 8. Проверка существования обратной связи (для bidirectional)
    IF request.direction == BIDIRECTIONAL THEN
        existingReverse = relationshipRepository.findBySourceAndTarget(
            request.targetRecordId, 
            request.sourceRecordId, 
            request.relationshipTypeId
        )
        IF existingReverse IS NOT NULL THEN
            THROW ValidationException("Bidirectional relationship already exists")
        END IF
    END IF
    
    // 9. Создание связи
    relationship = Relationship.builder()
        .id = UUID.randomUUID()
        .sourceRecord = sourceRecord
        .targetRecord = targetRecord
        .relationshipType = relationshipType
        .direction = request.direction
        .metadata = serializeMetadata(request.metadata)
        .createdBy = currentUserId
        .createdAt = NOW()
        .build()
    
    relationship = relationshipRepository.save(relationship)
    
    // 10. Логирование
    auditLogService.logAction(
        actionType: CREATE,
        entityType: RELATIONSHIP,
        entityId: relationship.id,
        entityName: "Relationship: " + sourceRecord.id + " -> " + targetRecord.id,
        modelId: sourceRecord.modelId,
        changes: {
            "sourceRecordId": sourceRecord.id,
            "targetRecordId": targetRecord.id,
            "relationshipType": relationshipType.name
        }
    )
    
    // 11. Возврат результата
    RETURN toRelationshipResponse(relationship)
END FUNCTION
```

---

## Алгоритм 2: Проверка циклических зависимостей

**Входные данные:**
```
sourceRecord: Record
targetRecord: Record
relationshipType: RelationshipType
```

**Выходные данные:**
```
hasCycle: Boolean
```

**Псевдокод:**
```
FUNCTION hasCycle(sourceRecord: Record, targetRecord: Record, relationshipType: RelationshipType) RETURNS Boolean
    // Используем алгоритм DFS (Depth-First Search) для поиска циклов
    
    visited = Set<UUID>()
    recursionStack = Set<UUID>()
    
    // Начинаем с targetRecord и ищем путь обратно к sourceRecord
    RETURN dfsCheckCycle(targetRecord.id, sourceRecord.id, relationshipType, visited, recursionStack)
END FUNCTION

FUNCTION dfsCheckCycle(
    currentId: UUID, 
    targetId: UUID, 
    relationshipType: RelationshipType,
    visited: Set<UUID>,
    recursionStack: Set<UUID>
) RETURNS Boolean
    
    // Если достигли целевой записи, значит есть цикл
    IF currentId == targetId THEN
        RETURN TRUE
    END IF
    
    // Помечаем текущую запись как посещенную
    visited.add(currentId)
    recursionStack.add(currentId)
    
    // Получаем все связи, где currentId является target
    outgoingRelationships = relationshipRepository.findBySourceAndType(currentId, relationshipType.id)
    
    FOR EACH relationship IN outgoingRelationships DO
        nextRecordId = relationship.targetRecord.id
        
        // Если следующая запись еще не посещена, рекурсивно проверяем
        IF NOT visited.contains(nextRecordId) THEN
            IF dfsCheckCycle(nextRecordId, targetId, relationshipType, visited, recursionStack) THEN
                RETURN TRUE
            END IF
        // Если следующая запись в стеке рекурсии, значит есть цикл
        ELSE IF recursionStack.contains(nextRecordId) THEN
            RETURN TRUE
        END IF
    END FOR
    
    // Убираем из стека рекурсии
    recursionStack.remove(currentId)
    RETURN FALSE
END FUNCTION
```

---

## Алгоритм 3: Получение графа связей для записи

**Входные данные:**
```
recordId: UUID
depth: Integer (максимальная глубина, опционально, по умолчанию 2)
relationshipTypeFilter: UUID (опционально)
modelFilter: UUID (опционально)
```

**Выходные данные:**
```
GraphResponse {
    nodes: List<NodeResponse> {
        id: UUID
        recordId: UUID
        recordName: String
        modelId: UUID
        modelName: String
        level: Integer
    }
    edges: List<EdgeResponse> {
        id: UUID
        sourceId: UUID
        targetId: UUID
        relationshipTypeId: UUID
        relationshipTypeName: String
        direction: Direction
        metadata: Map<String, Object>
    }
    centerNodeId: UUID
}
```

**Псевдокод:**
```
FUNCTION getRelationshipGraph(
    recordId: UUID, 
    depth: Integer, 
    relationshipTypeFilter: UUID, 
    modelFilter: UUID
) RETURNS GraphResponse
    
    // 1. Валидация
    IF recordId IS NULL THEN
        THROW ValidationException("Record ID is required")
    END IF
    
    IF depth IS NULL THEN
        depth = 2
    END IF
    
    IF depth < 1 OR depth > 5 THEN
        THROW ValidationException("Depth must be between 1 and 5")
    END IF
    
    // 2. Получение центральной записи
    centerRecord = recordRepository.findById(recordId)
    IF centerRecord IS NULL THEN
        THROW ResourceNotFoundException("Record not found: " + recordId)
    END IF
    
    // 3. Инициализация структур
    nodes = Map<UUID, NodeResponse>()
    edges = List<EdgeResponse>()
    visited = Set<UUID>()
    
    // 4. Добавление центрального узла
    centerNode = createNode(centerRecord, 0)
    nodes.put(centerRecord.id, centerNode)
    visited.add(centerRecord.id)
    
    // 5. Рекурсивный обход связей
    buildGraph(centerRecord.id, 0, depth, relationshipTypeFilter, modelFilter, nodes, edges, visited)
    
    // 6. Возврат результата
    RETURN GraphResponse.builder()
        .nodes = nodes.values().toList()
        .edges = edges
        .centerNodeId = centerRecord.id
        .build()
END FUNCTION

FUNCTION buildGraph(
    currentRecordId: UUID,
    currentLevel: Integer,
    maxDepth: Integer,
    relationshipTypeFilter: UUID,
    modelFilter: UUID,
    nodes: Map<UUID, NodeResponse>,
    edges: List<EdgeResponse>,
    visited: Set<UUID>
)
    // Если достигли максимальной глубины, прекращаем обход
    IF currentLevel >= maxDepth THEN
        RETURN
    END IF
    
    // Получение всех исходящих связей
    outgoingRelationships = relationshipRepository.findBySource(currentRecordId)
    
    FOR EACH relationship IN outgoingRelationships DO
        // Фильтрация по типу связи
        IF relationshipTypeFilter IS NOT NULL AND 
           relationship.relationshipType.id != relationshipTypeFilter THEN
            CONTINUE
        END IF
        
        // Фильтрация по модели целевой записи
        IF modelFilter IS NOT NULL AND 
           relationship.targetRecord.model.id != modelFilter THEN
            CONTINUE
        END IF
        
        targetRecord = relationship.targetRecord
        
        // Добавление целевой записи как узла (если еще не добавлена)
        IF NOT nodes.containsKey(targetRecord.id) THEN
            targetNode = createNode(targetRecord, currentLevel + 1)
            nodes.put(targetRecord.id, targetNode)
        END IF
        
        // Добавление ребра
        edge = createEdge(relationship)
        edges.add(edge)
        
        // Рекурсивный обход (если запись еще не посещена на этом уровне)
        IF NOT visited.contains(targetRecord.id) THEN
            visited.add(targetRecord.id)
            buildGraph(
                targetRecord.id, 
                currentLevel + 1, 
                maxDepth, 
                relationshipTypeFilter, 
                modelFilter, 
                nodes, 
                edges, 
                visited
            )
        END IF
    END FOR
    
    // Получение всех входящих связей (для bidirectional)
    incomingRelationships = relationshipRepository.findByTarget(currentRecordId)
    
    FOR EACH relationship IN incomingRelationships DO
        // Аналогичная обработка входящих связей
        // (код аналогичен обработке исходящих)
    END FOR
END FUNCTION

FUNCTION createNode(record: Record, level: Integer) RETURNS NodeResponse
    recordName = extractRecordName(record) // Извлечение имени из JSON data
    
    RETURN NodeResponse.builder()
        .id = UUID.randomUUID() // ID узла в графе
        .recordId = record.id
        .recordName = recordName
        .modelId = record.model.id
        .modelName = record.model.name
        .level = level
        .build()
END FUNCTION

FUNCTION createEdge(relationship: Relationship) RETURNS EdgeResponse
    RETURN EdgeResponse.builder()
        .id = relationship.id
        .sourceId = relationship.sourceRecord.id
        .targetId = relationship.targetRecord.id
        .relationshipTypeId = relationship.relationshipType.id
        .relationshipTypeName = relationship.relationshipType.name
        .direction = relationship.direction
        .metadata = deserializeMetadata(relationship.metadata)
        .build()
END FUNCTION
```

---

## Алгоритм 4: Массовое создание связей

**Входные данные:**
```
BatchCreateRelationshipRequest {
    sourceRecordIds: List<UUID>
    targetRecordId: UUID
    relationshipTypeId: UUID
    direction: Direction
    metadata: Map<String, Object> (опционально)
}
```

**Выходные данные:**
```
BatchCreateRelationshipResponse {
    totalCount: Integer
    successCount: Integer
    errorCount: Integer
    createdRelationships: List<RelationshipResponse>
    errors: List<ErrorResponse> {
        recordId: UUID
        errorMessage: String
    }
}
```

**Псевдокод:**
```
FUNCTION batchCreateRelationships(request: BatchCreateRelationshipRequest) RETURNS BatchCreateRelationshipResponse
    
    // 1. Валидация
    IF request.sourceRecordIds IS NULL OR request.sourceRecordIds.isEmpty() THEN
        THROW ValidationException("Source record IDs are required")
    END IF
    
    IF request.targetRecordId IS NULL THEN
        THROW ValidationException("Target record ID is required")
    END IF
    
    IF request.relationshipTypeId IS NULL THEN
        THROW ValidationException("Relationship type ID is required")
    END IF
    
    // 2. Получение целевой записи
    targetRecord = recordRepository.findById(request.targetRecordId)
    IF targetRecord IS NULL THEN
        THROW ResourceNotFoundException("Target record not found: " + request.targetRecordId)
    END IF
    
    // 3. Инициализация результатов
    createdRelationships = List<RelationshipResponse>()
    errors = List<ErrorResponse>()
    successCount = 0
    errorCount = 0
    
    // 4. Обработка каждой записи-источника
    FOR EACH sourceRecordId IN request.sourceRecordIds DO
        TRY
            // Создание запроса для одной связи
            singleRequest = CreateRelationshipRequest.builder()
                .sourceRecordId = sourceRecordId
                .targetRecordId = request.targetRecordId
                .relationshipTypeId = request.relationshipTypeId
                .direction = request.direction
                .metadata = request.metadata
                .build()
            
            // Создание связи
            relationship = createRelationship(singleRequest)
            createdRelationships.add(relationship)
            successCount = successCount + 1
            
        CATCH Exception AS e
            error = ErrorResponse.builder()
                .recordId = sourceRecordId
                .errorMessage = e.getMessage()
                .build()
            errors.add(error)
            errorCount = errorCount + 1
        END TRY
    END FOR
    
    // 5. Возврат результата
    RETURN BatchCreateRelationshipResponse.builder()
        .totalCount = request.sourceRecordIds.size()
        .successCount = successCount
        .errorCount = errorCount
        .createdRelationships = createdRelationships
        .errors = errors
        .build()
END FUNCTION
```

---

## Алгоритм 5: Удаление связи

**Входные данные:**
```
relationshipId: UUID
```

**Выходные данные:**
```
void
```

**Псевдокод:**
```
FUNCTION deleteRelationship(relationshipId: UUID)
    // 1. Валидация
    IF relationshipId IS NULL THEN
        THROW ValidationException("Relationship ID is required")
    END IF
    
    // 2. Получение связи
    relationship = relationshipRepository.findById(relationshipId)
    IF relationship IS NULL THEN
        THROW ResourceNotFoundException("Relationship not found: " + relationshipId)
    END IF
    
    // 3. Проверка прав доступа
    currentUserId = SecurityUtils.getCurrentUserId()
    IF NOT permissionService.checkPermission(currentUserId, RELATIONSHIP, DELETE) THEN
        THROW AccessDeniedException("User does not have permission to delete relationships")
    END IF
    
    // 4. Проверка зависимостей (если есть правила, запрещающие удаление)
    // Например, если связь используется в workflow или других процессах
    
    // 5. Soft delete (установка deleted_at)
    relationship.deletedAt = NOW()
    relationshipRepository.save(relationship)
    
    // 6. Логирование
    auditLogService.logAction(
        actionType: DELETE,
        entityType: RELATIONSHIP,
        entityId: relationship.id,
        entityName: "Relationship: " + relationship.sourceRecord.id + " -> " + relationship.targetRecord.id,
        modelId: relationship.sourceRecord.model.id,
        changes: null
    )
END FUNCTION
```

---

## Алгоритм 6: Создание типа связи

**Входные данные:**
```
CreateRelationshipTypeRequest {
    name: String
    description: String
    directionType: DirectionType (UNIDIRECTIONAL, BIDIRECTIONAL)
    cardinality: Cardinality (ONE_TO_ONE, ONE_TO_MANY, MANY_TO_MANY)
    validationRules: Map<String, Object> (опционально)
}
```

**Выходные данные:**
```
RelationshipTypeResponse {
    id: UUID
    name: String
    description: String
    directionType: DirectionType
    cardinality: Cardinality
    validationRules: Map<String, Object>
    isActive: Boolean
    createdAt: DateTime
    updatedAt: DateTime
}
```

**Псевдокод:**
```
FUNCTION createRelationshipType(request: CreateRelationshipTypeRequest) RETURNS RelationshipTypeResponse
    
    // 1. Валидация
    IF request.name IS NULL OR request.name.trim().isEmpty() THEN
        THROW ValidationException("Name is required")
    END IF
    
    IF request.directionType IS NULL THEN
        THROW ValidationException("Direction type is required")
    END IF
    
    IF request.cardinality IS NULL THEN
        THROW ValidationException("Cardinality is required")
    END IF
    
    // 2. Проверка уникальности имени
    existingType = relationshipTypeRepository.findByName(request.name)
    IF existingType IS NOT NULL THEN
        THROW ValidationException("Relationship type with this name already exists")
    END IF
    
    // 3. Проверка прав доступа (только администратор)
    currentUserId = SecurityUtils.getCurrentUserId()
    IF NOT userRoleService.hasRole(currentUserId, ADMIN) THEN
        THROW AccessDeniedException("Only administrators can create relationship types")
    END IF
    
    // 4. Создание типа связи
    relationshipType = RelationshipType.builder()
        .id = UUID.randomUUID()
        .name = request.name.trim()
        .description = request.description
        .directionType = request.directionType
        .cardinality = request.cardinality
        .validationRules = serializeValidationRules(request.validationRules)
        .isActive = TRUE
        .createdAt = NOW()
        .updatedAt = NOW()
        .build()
    
    relationshipType = relationshipTypeRepository.save(relationshipType)
    
    // 5. Логирование
    auditLogService.logAction(
        actionType: CREATE,
        entityType: RELATIONSHIP_TYPE,
        entityId: relationshipType.id,
        entityName: "Relationship type: " + relationshipType.name,
        modelId: NULL,
        changes: {
            "name": relationshipType.name,
            "cardinality": relationshipType.cardinality.toString()
        }
    )
    
    // 6. Возврат результата
    RETURN toRelationshipTypeResponse(relationshipType)
END FUNCTION
```

---

## Алгоритм 7: Создание правила для моделей

**Входные данные:**
```
CreateModelRelationshipRuleRequest {
    sourceModelId: UUID
    targetModelId: UUID
    relationshipTypeId: UUID
    allowed: Boolean
    maxConnections: Integer (опционально)
    validationRules: Map<String, Object> (опционально)
}
```

**Выходные данные:**
```
ModelRelationshipRuleResponse {
    id: UUID
    sourceModelId: UUID
    targetModelId: UUID
    relationshipTypeId: UUID
    allowed: Boolean
    maxConnections: Integer
    validationRules: Map<String, Object>
    createdAt: DateTime
    updatedAt: DateTime
}
```

**Псевдокод:**
```
FUNCTION createModelRelationshipRule(request: CreateModelRelationshipRuleRequest) RETURNS ModelRelationshipRuleResponse
    
    // 1. Валидация
    IF request.sourceModelId IS NULL THEN
        THROW ValidationException("Source model ID is required")
    END IF
    
    IF request.targetModelId IS NULL THEN
        THROW ValidationException("Target model ID is required")
    END IF
    
    IF request.relationshipTypeId IS NULL THEN
        THROW ValidationException("Relationship type ID is required")
    END IF
    
    // 2. Проверка существования моделей
    sourceModel = modelRepository.findById(request.sourceModelId)
    IF sourceModel IS NULL THEN
        THROW ResourceNotFoundException("Source model not found: " + request.sourceModelId)
    END IF
    
    targetModel = modelRepository.findById(request.targetModelId)
    IF targetModel IS NULL THEN
        THROW ResourceNotFoundException("Target model not found: " + request.targetModelId)
    END IF
    
    // 3. Проверка существования типа связи
    relationshipType = relationshipTypeRepository.findById(request.relationshipTypeId)
    IF relationshipType IS NULL THEN
        THROW ResourceNotFoundException("Relationship type not found: " + request.relationshipTypeId)
    END IF
    
    // 4. Проверка уникальности правила
    existingRule = modelRelationshipRuleRepository.findBySourceAndTargetAndType(
        request.sourceModelId,
        request.targetModelId,
        request.relationshipTypeId
    )
    IF existingRule IS NOT NULL THEN
        THROW ValidationException("Rule for this combination already exists")
    END IF
    
    // 5. Проверка прав доступа
    currentUserId = SecurityUtils.getCurrentUserId()
    IF NOT permissionService.checkPermission(currentUserId, MODEL, UPDATE) THEN
        THROW AccessDeniedException("User does not have permission to create model relationship rules")
    END IF
    
    // 6. Создание правила
    rule = ModelRelationshipRule.builder()
        .id = UUID.randomUUID()
        .sourceModel = sourceModel
        .targetModel = targetModel
        .relationshipType = relationshipType
        .allowed = request.allowed
        .maxConnections = request.maxConnections
        .validationRules = serializeValidationRules(request.validationRules)
        .createdAt = NOW()
        .updatedAt = NOW()
        .build()
    
    rule = modelRelationshipRuleRepository.save(rule)
    
    // 7. Логирование
    auditLogService.logAction(
        actionType: CREATE,
        entityType: MODEL_RELATIONSHIP_RULE,
        entityId: rule.id,
        entityName: "Model relationship rule: " + sourceModel.name + " -> " + targetModel.name,
        modelId: sourceModel.id,
        changes: {
            "sourceModelId": sourceModel.id,
            "targetModelId": targetModel.id,
            "allowed": request.allowed
        }
    )
    
    // 8. Возврат результата
    RETURN toModelRelationshipRuleResponse(rule)
END FUNCTION
```

---

## Алгоритм 8: Поиск и фильтрация в графе

**Входные данные:**
```
SearchGraphRequest {
    recordId: UUID
    searchQuery: String (опционально)
    relationshipTypeFilter: UUID (опционально)
    modelFilter: UUID (опционально)
    dateFrom: DateTime (опционально)
    dateTo: DateTime (опционально)
    maxDepth: Integer (опционально, по умолчанию 2)
}
```

**Выходные данные:**
```
GraphResponse {
    nodes: List<NodeResponse>
    edges: List<EdgeResponse>
    centerNodeId: UUID
    filteredNodeCount: Integer
    totalNodeCount: Integer
}
```

**Псевдокод:**
```
FUNCTION searchGraph(request: SearchGraphRequest) RETURNS GraphResponse
    
    // 1. Получение базового графа
    baseGraph = getRelationshipGraph(
        request.recordId,
        request.maxDepth,
        request.relationshipTypeFilter,
        request.modelFilter
    )
    
    // 2. Фильтрация по поисковому запросу
    IF request.searchQuery IS NOT NULL AND NOT request.searchQuery.trim().isEmpty() THEN
        filteredNodes = filterNodesBySearch(baseGraph.nodes, request.searchQuery)
        filteredEdges = filterEdgesByNodes(baseGraph.edges, filteredNodes)
        
        baseGraph.nodes = filteredNodes
        baseGraph.edges = filteredEdges
    END IF
    
    // 3. Фильтрация по дате создания связи
    IF request.dateFrom IS NOT NULL OR request.dateTo IS NOT NULL THEN
        filteredEdges = filterEdgesByDate(baseGraph.edges, request.dateFrom, request.dateTo)
        // Удаляем узлы, которые не имеют связей после фильтрации
        filteredNodes = removeOrphanNodes(baseGraph.nodes, filteredEdges)
        
        baseGraph.nodes = filteredNodes
        baseGraph.edges = filteredEdges
    END IF
    
    // 4. Подсчет статистики
    baseGraph.filteredNodeCount = baseGraph.nodes.size()
    baseGraph.totalNodeCount = baseGraph.nodes.size() // В реальности нужно получить общее количество
    
    // 5. Возврат результата
    RETURN baseGraph
END FUNCTION

FUNCTION filterNodesBySearch(nodes: List<NodeResponse>, searchQuery: String) RETURNS List<NodeResponse>
    filteredNodes = List<NodeResponse>()
    searchLower = searchQuery.toLowerCase()
    
    FOR EACH node IN nodes DO
        // Поиск по имени записи
        IF node.recordName.toLowerCase().contains(searchLower) THEN
            filteredNodes.add(node)
            CONTINUE
        END IF
        
        // Поиск по ID записи
        IF node.recordId.toString().contains(searchLower) THEN
            filteredNodes.add(node)
            CONTINUE
        END IF
        
        // Поиск по имени модели
        IF node.modelName.toLowerCase().contains(searchLower) THEN
            filteredNodes.add(node)
            CONTINUE
        END IF
    END FOR
    
    RETURN filteredNodes
END FUNCTION

FUNCTION filterEdgesByDate(
    edges: List<EdgeResponse>, 
    dateFrom: DateTime, 
    dateTo: DateTime
) RETURNS List<EdgeResponse>
    filteredEdges = List<EdgeResponse>()
    
    FOR EACH edge IN edges DO
        relationship = relationshipRepository.findById(edge.id)
        createdAt = relationship.createdAt
        
        IF dateFrom IS NOT NULL AND createdAt < dateFrom THEN
            CONTINUE
        END IF
        
        IF dateTo IS NOT NULL AND createdAt > dateTo THEN
            CONTINUE
        END IF
        
        filteredEdges.add(edge)
    END FOR
    
    RETURN filteredEdges
END FUNCTION
```

---

**Следующий шаг:** SPARC Phase 3: Architecture
