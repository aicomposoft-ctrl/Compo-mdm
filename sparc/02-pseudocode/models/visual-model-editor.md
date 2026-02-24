# Псевдокод: Графический Low-Code Интерфейс для Моделей Данных

## Связь со спецификацией
- Спецификация: [visual-model-editor.md](../01-specification/models/visual-model-editor.md)
- Компоненты: VisualModelEditor, ModelCanvas, AttributeToolbox, AttributeLibrary

## Описание
Алгоритмы для визуального редактора моделей данных, включая загрузку, отображение, редактирование и сохранение моделей через графический интерфейс.

---

## Алгоритм 1: Загрузка модели для визуализации

### Описание
Преобразование модели из API в структуру для визуализации (узлы и ребра).

### Входные данные
- `modelId`: UUID - идентификатор модели
- `includeRelationships`: Boolean - включать ли связи с другими моделями

### Выходные данные
- `VisualModelStructure`: Структура для визуализации
  - `model`: VisualModelNode
  - `relatedModels`: List<VisualModelNode>
  - `relationships`: List<VisualRelationshipEdge>

### Алгоритм

```
FUNCTION loadModelForVisualization(modelId, includeRelationships):
    // Шаг 1: Загрузить модель из API
    model = API.GET("/api/v1/models/" + modelId)
    IF model IS NULL:
        THROW NotFoundException("Model not found")
    END IF
    
    // Шаг 2: Создать узел модели
    modelNode = NEW VisualModelNode(
        id: model.id,
        type: "model",
        name: model.name,
        description: model.description,
        position: CALCULATE initialPosition(), // Центр canvas
        attributes: [],
        relationships: []
    )
    
    // Шаг 3: Преобразовать атрибуты в узлы
    attributeNodes = []
    angle = 0
    radius = 150 // Расстояние от центра модели
    angleStep = 360 / model.attributes.length
    
    FOR EACH attribute IN model.attributes:
        // Вычислить позицию атрибута по кругу вокруг модели
        x = modelNode.position.x + radius * COS(angle)
        y = modelNode.position.y + radius * SIN(angle)
        
        attributeNode = NEW VisualAttributeNode(
            id: attribute.id,
            type: "attribute",
            name: attribute.name,
            dataType: attribute.dataType,
            required: attribute.required,
            uniqueConstraint: attribute.uniqueConstraint,
            validationRules: attribute.validationRules,
            unit: attribute.unit,
            position: { x: x, y: y },
            parentModelId: model.id
        )
        
        ADD attributeNode TO attributeNodes
        angle = angle + angleStep
    END FOR
    
    modelNode.attributes = attributeNodes
    
    // Шаг 4: Загрузить связи, если нужно
    relationships = []
    relatedModels = []
    
    IF includeRelationships:
        relationshipsData = API.GET("/api/v1/relationships/graph/" + modelId)
        
        FOR EACH relationship IN relationshipsData:
            // Определить целевую модель
            targetModelId = IF relationship.sourceRecordId = modelId 
                THEN relationship.targetRecordId 
                ELSE relationship.sourceRecordId
            END IF
            
            // Загрузить целевую модель
            targetModel = API.GET("/api/v1/models/" + targetModelId)
            
            // Создать узел связанной модели (упрощенный, только для отображения)
            relatedModelNode = NEW VisualModelNode(
                id: targetModel.id,
                type: "model",
                name: targetModel.name,
                position: CALCULATE positionForRelatedModel(modelNode.position, relationships.length)
            )
            
            ADD relatedModelNode TO relatedModels
            
            // Создать ребро связи
            edge = NEW VisualRelationshipEdge(
                id: relationship.id,
                type: "relationship",
                sourceModelId: model.id,
                targetModelId: targetModel.id,
                relationshipType: relationship.relationshipType.type,
                name: relationship.relationshipType.name
            )
            
            ADD edge TO relationships
        END FOR
    END IF
    
    // Шаг 5: Вернуть структуру
    RETURN NEW VisualModelStructure(
        model: modelNode,
        relatedModels: relatedModels,
        relationships: relationships
    )
END FUNCTION

FUNCTION calculateInitialPosition():
    // Центр canvas (предполагаем размер 1920x1080)
    RETURN { x: 960, y: 540 }
END FUNCTION

FUNCTION calculatePositionForRelatedModel(modelPosition, index):
    // Расположить связанные модели справа от основной
    offsetX = 400 + (index * 50)
    offsetY = -100 + (index * 200)
    RETURN { 
        x: modelPosition.x + offsetX, 
        y: modelPosition.y + offsetY 
    }
END FUNCTION
```

### Сложность
- Временная: O(n + m), где n - количество атрибутов, m - количество связей
- Пространственная: O(n + m)

---

## Алгоритм 2: Добавление атрибута через drag-and-drop

### Описание
Обработка перетаскивания атрибута из toolbox или библиотеки на canvas.

### Входные данные
- `dragData`: DragData - данные перетаскивания
  - `type`: String - "toolbox" или "library"
  - `attributeType`: AttributeType - тип атрибута (если из toolbox)
  - `templateId`: UUID - ID шаблона (если из библиотеки)
- `dropPosition`: Position - позиция на canvas { x, y }
- `modelId`: UUID - идентификатор модели

### Выходные данные
- `VisualAttributeNode`: Созданный узел атрибута

### Алгоритм

```
FUNCTION handleAttributeDrop(dragData, dropPosition, modelId):
    // Шаг 1: Определить тип и данные атрибута
    attributeData = NULL
    
    IF dragData.type = "toolbox":
        // Создать новый атрибут из типа
        attributeData = NEW AttributeData(
            dataType: dragData.attributeType,
            name: GENERATE defaultName(dragData.attributeType), // "new_string", "new_integer", etc.
            required: false,
            uniqueConstraint: false,
            validationRules: GET defaultValidationRules(dragData.attributeType)
        )
    ELSE IF dragData.type = "library":
        // Загрузить шаблон из библиотеки
        template = API.GET("/api/v1/attribute-templates/" + dragData.templateId)
        IF template IS NULL:
            THROW NotFoundException("Template not found")
        END IF
        
        // Копировать данные шаблона
        attributeData = NEW AttributeData(
            dataType: template.dataType,
            name: template.name + "_copy", // Добавить суффикс для уникальности
            required: false, // Сбросить, пользователь может изменить
            uniqueConstraint: false,
            validationRules: template.validationRules,
            unit: template.unit,
            description: template.description
        )
    END IF
    
    // Шаг 2: Валидация позиции (проверить, что не выходит за границы canvas)
    IF NOT isValidPosition(dropPosition):
        THROW ValidationException("Invalid drop position")
    END IF
    
    // Шаг 3: Проверить, что позиция не слишком близко к другим узлам
    existingNodes = GET all attribute nodes FOR modelId
    FOR EACH node IN existingNodes:
        distance = CALCULATE distance(dropPosition, node.position)
        IF distance < MIN_DISTANCE: // MIN_DISTANCE = 50px
            // Автоматически сдвинуть позицию
            dropPosition = CALCULATE adjustedPosition(dropPosition, node.position)
        END IF
    END FOR
    
    // Шаг 4: Создать визуальный узел
    attributeNode = NEW VisualAttributeNode(
        id: GENERATE UUID(),
        type: "attribute",
        name: attributeData.name,
        dataType: attributeData.dataType,
        required: attributeData.required,
        uniqueConstraint: attributeData.uniqueConstraint,
        validationRules: attributeData.validationRules,
        unit: attributeData.unit,
        position: dropPosition,
        parentModelId: modelId,
        isNew: true // Флаг, что еще не сохранен
    )
    
    // Шаг 5: Добавить узел в состояние редактора
    ADD attributeNode TO editorState.attributeNodes
    
    // Шаг 6: Открыть панель редактирования для настройки атрибута
    OPEN propertiesPanel(attributeNode)
    
    // Шаг 7: Обновить счетчик использования шаблона (если из библиотеки)
    IF dragData.type = "library":
        API.POST("/api/v1/attribute-templates/" + dragData.templateId + "/increment-usage")
    END IF
    
    RETURN attributeNode
END FUNCTION

FUNCTION generateDefaultName(attributeType):
    typeNames = {
        "STRING": "new_string",
        "INTEGER": "new_integer",
        "FLOAT": "new_float",
        "DATE": "new_date",
        "TIME": "new_time",
        "DATETIME": "new_datetime",
        "BOOLEAN": "new_boolean",
        "COMPOSITE": "new_composite",
        "REFERENCE": "new_reference",
        "REFERENCE_ARRAY": "new_reference_array",
        "ENUM": "new_enum"
    }
    RETURN typeNames[attributeType] OR "new_attribute"
END FUNCTION

FUNCTION getDefaultValidationRules(attributeType):
    rules = {}
    
    IF attributeType = "STRING":
        rules.maxLength = 255
    ELSE IF attributeType = "INTEGER":
        rules.min = -2147483648
        rules.max = 2147483647
    ELSE IF attributeType = "FLOAT":
        rules.min = -3.4028235e38
        rules.max = 3.4028235e38
    END IF
    
    RETURN rules
END FUNCTION

FUNCTION isValidPosition(position):
    // Проверить границы canvas
    IF position.x < 0 OR position.x > CANVAS_WIDTH:
        RETURN false
    END IF
    IF position.y < 0 OR position.y > CANVAS_HEIGHT:
        RETURN false
    END IF
    RETURN true
END FUNCTION

FUNCTION calculateDistance(pos1, pos2):
    dx = pos1.x - pos2.x
    dy = pos1.y - pos2.y
    RETURN SQRT(dx * dx + dy * dy)
END FUNCTION

FUNCTION calculateAdjustedPosition(newPos, existingPos):
    // Сдвинуть новую позицию в сторону от существующей
    angle = ATAN2(newPos.y - existingPos.y, newPos.x - existingPos.x)
    offset = MIN_DISTANCE + 10
    RETURN {
        x: existingPos.x + offset * COS(angle),
        y: existingPos.y + offset * SIN(angle)
    }
END FUNCTION
```

### Сложность
- Временная: O(n), где n - количество существующих узлов
- Пространственная: O(1)

---

## Алгоритм 3: Сохранение модели из визуального редактора

### Описание
Сохранение изменений модели, созданных в визуальном редакторе.

### Входные данные
- `modelId`: UUID - идентификатор модели (NULL для новой модели)
- `visualStructure`: VisualModelStructure - структура из редактора
- `userId`: UUID - идентификатор пользователя

### Выходные данные
- `ModelResponse`: Сохраненная модель

### Алгоритм

```
FUNCTION saveModelFromVisualEditor(modelId, visualStructure, userId):
    // Шаг 1: Валидация структуры
    validationResult = validateVisualStructure(visualStructure)
    IF NOT validationResult.isValid:
        THROW ValidationException("Validation failed: " + validationResult.errors)
    END IF
    
    // Шаг 2: Преобразовать визуальную структуру в API формат
    modelData = NEW CreateModelRequest OR UpdateModelRequest
    
    modelData.name = visualStructure.model.name
    modelData.description = visualStructure.model.description
    
    // Шаг 3: Преобразовать атрибуты
    attributes = []
    FOR EACH attributeNode IN visualStructure.model.attributes:
        attribute = NEW CreateAttributeRequest(
            name: attributeNode.name,
            dataType: attributeNode.dataType,
            required: attributeNode.required,
            uniqueConstraint: attributeNode.uniqueConstraint,
            validationRules: attributeNode.validationRules,
            unit: attributeNode.unit,
            description: attributeNode.description
        )
        ADD attribute TO attributes
    END FOR
    
    modelData.attributes = attributes
    
    // Шаг 4: Сохранить модель через API
    IF modelId IS NULL:
        // Создание новой модели
        savedModel = API.POST("/api/v1/models", modelData)
    ELSE:
        // Обновление существующей модели
        savedModel = API.PUT("/api/v1/models/" + modelId, modelData)
    END IF
    
    // Шаг 5: Сохранить связи (если есть изменения)
    IF visualStructure.relationships IS NOT EMPTY:
        FOR EACH relationship IN visualStructure.relationships:
            IF relationship.isNew:
                // Создать новую связь
                relationshipRequest = NEW CreateRelationshipRequest(
                    sourceModelId: relationship.sourceModelId,
                    targetModelId: relationship.targetModelId,
                    relationshipTypeId: relationship.relationshipTypeId,
                    direction: relationship.direction
                )
                API.POST("/api/v1/relationships", relationshipRequest)
            END IF
        END FOR
    END IF
    
    // Шаг 6: Сохранить позиции узлов (опционально, для восстановления layout)
    IF modelId IS NOT NULL:
        layoutData = {
            modelPosition: visualStructure.model.position,
            attributePositions: MAP attributeNode.id TO attributeNode.position
        }
        API.POST("/api/v1/models/" + savedModel.id + "/layout", layoutData)
    END IF
    
    // Шаг 7: Логирование действия
    LOG audit("model.saved", {
        modelId: savedModel.id,
        userId: userId,
        attributesCount: attributes.length,
        isNew: modelId IS NULL
    })
    
    RETURN savedModel
END FUNCTION
```

### Сложность
- Временная: O(n + m), где n - количество атрибутов, m - количество связей
- Пространственная: O(n + m)

---

## Алгоритм 4: Валидация визуальной структуры модели

### Описание
Валидация структуры модели перед сохранением.

### Входные данные
- `visualStructure`: VisualModelStructure - структура для валидации

### Выходные данные
- `ValidationResult`: Результат валидации
  - `isValid`: Boolean
  - `errors`: List<ValidationError>

### Алгоритм

```
FUNCTION validateVisualStructure(visualStructure):
    errors = []
    
    // Шаг 1: Валидация модели
    IF visualStructure.model.name IS NULL OR visualStructure.model.name.trim() IS EMPTY:
        ADD error("model.name", "Название модели обязательно") TO errors
    END IF
    
    IF visualStructure.model.name.length < 2:
        ADD error("model.name", "Название должно быть минимум 2 символа") TO errors
    END IF
    
    IF visualStructure.model.name.length > 255:
        ADD error("model.name", "Название не должно превышать 255 символов") TO errors
    END IF
    
    // Шаг 2: Валидация атрибутов
    attributeNames = []
    FOR EACH attributeNode IN visualStructure.model.attributes:
        // Проверка названия
        IF attributeNode.name IS NULL OR attributeNode.name.trim() IS EMPTY:
            ADD error("attributes[" + index + "].name", "Название атрибута обязательно") TO errors
        END IF
        
        // Проверка уникальности названий
        IF attributeNode.name IN attributeNames:
            ADD error("attributes[" + index + "].name", "Название атрибута должно быть уникальным") TO errors
        ELSE:
            ADD attributeNode.name TO attributeNames
        END IF
        
        // Валидация типа данных
        IF NOT isValidAttributeType(attributeNode.dataType):
            ADD error("attributes[" + index + "].dataType", "Недопустимый тип данных") TO errors
        END IF
        
        // Валидация validationRules
        IF attributeNode.validationRules IS NOT NULL:
            validationErrors = validateAttributeRules(attributeNode.dataType, attributeNode.validationRules)
            ADD validationErrors TO errors
        END IF
        
        // Валидация единиц измерения (только для числовых типов)
        IF attributeNode.unit IS NOT NULL:
            IF NOT isNumericType(attributeNode.dataType):
                ADD error("attributes[" + index + "].unit", "Единицы измерения доступны только для числовых типов") TO errors
            END IF
        END IF
    END FOR
    
    // Шаг 3: Проверка минимального количества атрибутов
    IF visualStructure.model.attributes.length = 0:
        ADD error("attributes", "Модель должна содержать хотя бы один атрибут") TO errors
    END IF
    
    // Шаг 4: Валидация связей
    FOR EACH relationship IN visualStructure.relationships:
        IF relationship.sourceModelId = relationship.targetModelId:
            ADD error("relationships[" + index + "]", "Модель не может быть связана сама с собой") TO errors
        END IF
        
        IF relationship.relationshipType IS NULL:
            ADD error("relationships[" + index + "].type", "Тип связи обязателен") TO errors
        END IF
    END FOR
    
    // Шаг 5: Вернуть результат
    RETURN NEW ValidationResult(
        isValid: errors.length = 0,
        errors: errors
    )
END FUNCTION

FUNCTION isValidAttributeType(dataType):
    validTypes = ["STRING", "INTEGER", "FLOAT", "DATE", "TIME", "DATETIME", 
                  "BOOLEAN", "COMPOSITE", "REFERENCE", "REFERENCE_ARRAY", "ENUM"]
    RETURN dataType IN validTypes
END FUNCTION

FUNCTION isNumericType(dataType):
    RETURN dataType = "INTEGER" OR dataType = "FLOAT"
END FUNCTION

FUNCTION validateAttributeRules(dataType, rules):
    errors = []
    
    IF dataType = "STRING":
        IF rules.maxLength IS NOT NULL AND rules.maxLength < 1:
            ADD error("validationRules.maxLength", "Максимальная длина должна быть положительным числом") TO errors
        END IF
    ELSE IF dataType = "INTEGER" OR dataType = "FLOAT":
        IF rules.min IS NOT NULL AND rules.max IS NOT NULL:
            IF rules.min > rules.max:
                ADD error("validationRules", "Минимальное значение не может быть больше максимального") TO errors
            END IF
        END IF
    ELSE IF dataType = "ENUM":
        IF rules.values IS NULL OR rules.values.length = 0:
            ADD error("validationRules.values", "Для ENUM типа необходимо указать список значений") TO errors
        END IF
    END IF
    
    RETURN errors
END FUNCTION
```

### Сложность
- Временная: O(n), где n - количество атрибутов
- Пространственная: O(n)

---

## Алгоритм 5: Автоматическое расположение узлов (Layout)

### Описание
Автоматическое расположение узлов модели на canvas для лучшей визуализации.

### Входные данные
- `modelNode`: VisualModelNode - узел модели
- `attributeNodes`: List<VisualAttributeNode> - список узлов атрибутов
- `layoutType`: String - тип layout ("circular", "hierarchical", "force-directed")

### Выходные данные
- `List<Position>`: Обновленные позиции узлов

### Алгоритм

```
FUNCTION calculateLayout(modelNode, attributeNodes, layoutType):
    IF layoutType = "circular":
        RETURN calculateCircularLayout(modelNode, attributeNodes)
    ELSE IF layoutType = "hierarchical":
        RETURN calculateHierarchicalLayout(modelNode, attributeNodes)
    ELSE IF layoutType = "force-directed":
        RETURN calculateForceDirectedLayout(modelNode, attributeNodes)
    ELSE:
        RETURN calculateCircularLayout(modelNode, attributeNodes) // По умолчанию
    END IF
END FUNCTION

FUNCTION calculateCircularLayout(modelNode, attributeNodes):
    // Расположить атрибуты по кругу вокруг модели
    centerX = modelNode.position.x
    centerY = modelNode.position.y
    radius = 200 // Радиус круга
    angleStep = 360 / attributeNodes.length
    
    positions = []
    angle = 0
    
    FOR EACH attributeNode IN attributeNodes:
        x = centerX + radius * COS(angle * PI / 180)
        y = centerY + radius * SIN(angle * PI / 180)
        
        positions[attributeNode.id] = { x: x, y: y }
        angle = angle + angleStep
    END FOR
    
    RETURN positions
END FUNCTION

FUNCTION calculateHierarchicalLayout(modelNode, attributeNodes):
    // Расположить атрибуты в виде дерева
    centerX = modelNode.position.x
    centerY = modelNode.position.y
    
    // Группировать атрибуты по типам
    groups = GROUP attributeNodes BY dataType
    
    positions = []
    currentY = centerY - 150
    groupSpacing = 100
    
    FOR EACH group IN groups:
        currentX = centerX - (group.items.length * 80) / 2
        
        FOR EACH attributeNode IN group.items:
            positions[attributeNode.id] = { x: currentX, y: currentY }
            currentX = currentX + 80
        END FOR
        
        currentY = currentY + groupSpacing
    END FOR
    
    RETURN positions
END FUNCTION

FUNCTION calculateForceDirectedLayout(modelNode, attributeNodes):
    // Упрощенный алгоритм force-directed layout
    // Использует физическую симуляцию для оптимального расположения
    
    positions = INITIALIZE positions FROM attributeNodes
    
    // Итерации симуляции
    FOR iteration = 1 TO MAX_ITERATIONS: // MAX_ITERATIONS = 100
        forces = CALCULATE forces(positions, modelNode.position)
        
        FOR EACH attributeNode IN attributeNodes:
            // Применить силу отталкивания от модели
            repulsionForce = CALCULATE repulsionForce(
                positions[attributeNode.id], 
                modelNode.position
            )
            
            // Применить силу притяжения к модели (связь)
            attractionForce = CALCULATE attractionForce(
                positions[attributeNode.id],
                modelNode.position,
                targetDistance: 150
            )
            
            // Применить силу отталкивания от других атрибутов
            FOR EACH otherNode IN attributeNodes:
                IF otherNode.id != attributeNode.id:
                    repulsionForce = repulsionForce + CALCULATE repulsionForce(
                        positions[attributeNode.id],
                        positions[otherNode.id]
                    )
                END IF
            END FOR
            
            // Обновить позицию
            positions[attributeNode.id] = positions[attributeNode.id] + 
                (repulsionForce + attractionForce) * DAMPING_FACTOR
        END FOR
    END FOR
    
    RETURN positions
END FUNCTION

FUNCTION calculateRepulsionForce(pos1, pos2):
    dx = pos2.x - pos1.x
    dy = pos2.y - pos1.y
    distance = SQRT(dx * dx + dy * dy)
    
    IF distance < MIN_DISTANCE:
        distance = MIN_DISTANCE
    END IF
    
    force = REPULSION_CONSTANT / (distance * distance)
    angle = ATAN2(dy, dx)
    
    RETURN {
        x: -force * COS(angle),
        y: -force * SIN(angle)
    }
END FUNCTION

FUNCTION calculateAttractionForce(pos1, pos2, targetDistance):
    dx = pos2.x - pos1.x
    dy = pos2.y - pos1.y
    distance = SQRT(dx * dx + dy * dy)
    
    IF distance < MIN_DISTANCE:
        distance = MIN_DISTANCE
    END IF
    
    force = (distance - targetDistance) * ATTRACTION_CONSTANT
    angle = ATAN2(dy, dx)
    
    RETURN {
        x: force * COS(angle),
        y: force * SIN(angle)
    }
END FUNCTION
```

### Сложность
- Временная: 
  - Circular: O(n)
  - Hierarchical: O(n)
  - Force-directed: O(n² * iterations)
- Пространственная: O(n)

---

## Алгоритм 6: Работа с библиотекой атрибутов

### Описание
Управление библиотекой переиспользуемых атрибутов.

### Входные данные
- `action`: String - действие ("save", "load", "search", "delete")
- `data`: Object - данные в зависимости от действия

### Выходные данные
- Зависит от действия

### Алгоритм

```
FUNCTION handleAttributeLibrary(action, data):
    IF action = "save":
        RETURN saveAttributeToLibrary(data.attributeNode, data.userId)
    ELSE IF action = "load":
        RETURN loadAttributeTemplates(data.searchQuery)
    ELSE IF action = "search":
        RETURN searchAttributeTemplates(data.query)
    ELSE IF action = "delete":
        RETURN deleteAttributeTemplate(data.templateId, data.userId)
    END IF
END FUNCTION

FUNCTION saveAttributeToLibrary(attributeNode, userId):
    // Шаг 1: Валидация
    IF attributeNode.name IS NULL:
        THROW ValidationException("Attribute name is required")
    END IF
    
    // Шаг 2: Создать шаблон
    template = NEW AttributeTemplate(
        name: attributeNode.name,
        dataType: attributeNode.dataType,
        description: attributeNode.description,
        validationRules: attributeNode.validationRules,
        unit: attributeNode.unit,
        createdBy: userId
    )
    
    // Шаг 3: Сохранить через API
    savedTemplate = API.POST("/api/v1/attribute-templates", template)
    
    // Шаг 4: Обновить UI библиотеки
    REFRESH attributeLibrary
    
    RETURN savedTemplate
END FUNCTION

FUNCTION loadAttributeTemplates(searchQuery):
    IF searchQuery IS NOT NULL AND searchQuery.trim() IS NOT EMPTY:
        templates = API.GET("/api/v1/attribute-templates?search=" + searchQuery)
    ELSE:
        templates = API.GET("/api/v1/attribute-templates")
    END IF
    
    // Сортировать по популярности (usageCount)
    SORT templates BY usageCount DESC
    
    RETURN templates
END FUNCTION

FUNCTION searchAttributeTemplates(query):
    // Поиск по названию и описанию
    templates = API.GET("/api/v1/attribute-templates?search=" + query)
    
    // Фильтрация на клиенте (опционально, если API не поддерживает)
    filtered = []
    FOR EACH template IN templates:
        IF template.name CONTAINS query OR template.description CONTAINS query:
            ADD template TO filtered
        END IF
    END FOR
    
    RETURN filtered
END FUNCTION

FUNCTION deleteAttributeTemplate(templateId, userId):
    // Проверить права (только создатель или администратор)
    template = API.GET("/api/v1/attribute-templates/" + templateId)
    
    IF template.createdBy != userId AND NOT isAdmin(userId):
        THROW PermissionException("Only template creator or admin can delete")
    END IF
    
    // Удалить через API
    API.DELETE("/api/v1/attribute-templates/" + templateId)
    
    // Обновить UI
    REFRESH attributeLibrary
    
    RETURN success
END FUNCTION
```

### Сложность
- Временная: O(n) для поиска, O(1) для сохранения/удаления
- Пространственная: O(n)

---

## Алгоритм 7: Создание связи между моделями

### Описание
Создание визуальной связи между текущей моделью и другой моделью.

### Входные данные
- `sourceModelId`: UUID - исходная модель
- `targetModelId`: UUID - целевая модель
- `relationshipType`: String - тип связи ("ONE_TO_ONE", "ONE_TO_MANY", "MANY_TO_MANY")
- `relationshipTypeId`: UUID - ID типа связи из RelationshipType

### Выходные данные
- `VisualRelationshipEdge`: Созданное ребро связи

### Алгоритм

```
FUNCTION createModelRelationship(sourceModelId, targetModelId, relationshipType, relationshipTypeId):
    // Шаг 1: Валидация
    IF sourceModelId = targetModelId:
        THROW ValidationException("Model cannot be related to itself")
    END IF
    
    // Шаг 2: Проверить существование моделей
    sourceModel = API.GET("/api/v1/models/" + sourceModelId)
    targetModel = API.GET("/api/v1/models/" + targetModelId)
    
    IF sourceModel IS NULL OR targetModel IS NULL:
        THROW NotFoundException("One or both models not found")
    END IF
    
    // Шаг 3: Проверить правила моделей (ModelRelationshipRule)
    rules = API.GET("/api/v1/relationships/rules/models/" + sourceModelId)
    
    FOR EACH rule IN rules:
        IF rule.sourceModelId = sourceModelId AND rule.targetModelId = targetModelId:
            IF NOT rule.allowed:
                THROW ValidationException("Relationship between these models is not allowed")
            END IF
            
            // Проверить ограничение на количество связей
            IF rule.maxConnections IS NOT NULL:
                currentConnections = COUNT relationships WHERE 
                    sourceModelId = sourceModelId AND 
                    targetModelId = targetModelId
                
                IF currentConnections >= rule.maxConnections:
                    THROW ValidationException("Maximum number of connections reached")
                END IF
            END IF
        END IF
    END FOR
    
    // Шаг 4: Создать связь через API
    relationshipRequest = NEW CreateRelationshipRequest(
        sourceModelId: sourceModelId,
        targetModelId: targetModelId,
        relationshipTypeId: relationshipTypeId,
        direction: "FORWARD"
    )
    
    relationship = API.POST("/api/v1/relationships", relationshipRequest)
    
    // Шаг 5: Создать визуальное ребро
    edge = NEW VisualRelationshipEdge(
        id: relationship.id,
        type: "relationship",
        sourceModelId: sourceModelId,
        targetModelId: targetModelId,
        relationshipType: relationshipType,
        name: relationship.relationshipType.name
    )
    
    // Шаг 6: Добавить в граф
    ADD edge TO visualGraph.edges
    
    RETURN edge
END FUNCTION
```

### Сложность
- Временная: O(n), где n - количество правил
- Пространственная: O(1)

---

## Примечания

1. **Производительность:** Для больших моделей (>100 атрибутов) рекомендуется использовать виртуализацию узлов и ленивую загрузку.

2. **Сохранение позиций:** Позиции узлов можно сохранять в отдельной таблице `model_layouts` для восстановления пользовательского расположения.

3. **Undo/Redo:** Рекомендуется реализовать систему отмены/повтора действий через паттерн Command.

4. **Оптимизация рендеринга:** Использовать React.memo и useMemo для оптимизации перерисовки графа.

---

**Статус:** ✅ Псевдокод завершен  
**Следующий шаг:** SPARC Phase 3: Архитектура
