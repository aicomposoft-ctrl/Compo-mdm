# Псевдокод: Создание записи в модели данных

## Связь со спецификацией
- Спецификация: [create-record.md](../01-specification/records/create-record.md)
- Функция: `RecordService.createRecord()`

## Описание
Алгоритм создания новой записи в модели данных с валидацией данных согласно атрибутам модели.

## Входные данные
- `modelId`: UUID - идентификатор модели
- `request`: CreateRecordRequest - данные записи
  - `data`: Map<String, Object> - JSON объект с данными записи
- `userId`: UUID - идентификатор пользователя

## Выходные данные
- `RecordResponse`: Созданная запись с ID и метаданными

## Алгоритм

```
FUNCTION createRecord(modelId, request, userId):
    // Шаг 1: Проверка существования модели
    model = FIND model WHERE id = modelId
    IF model DOES NOT EXIST:
        THROW ResourceNotFoundException("Модель с ID " + modelId + " не найдена")
    END IF
    
    // Шаг 2: Загрузка атрибутов модели
    attributes = GET all attributes WHERE model_id = modelId
    
    // Шаг 3: Валидация данных записи
    validationResult = validateRecordData(request.data, attributes, modelId)
    IF NOT validationResult.isValid:
        THROW ValidationException(validationResult.errors)
    END IF
    
    // Шаг 4: Обработка данных (нормализация, преобразование)
    normalizedData = normalizeRecordData(request.data, attributes)
    
    // Шаг 5: Проверка уникальности для атрибутов с uniqueConstraint
    FOR EACH attribute IN attributes:
        IF attribute.uniqueConstraint IS TRUE:
            existingRecord = FIND record WHERE 
                model_id = modelId AND 
                data->>attribute.name = normalizedData[attribute.name]
            IF existingRecord EXISTS:
                THROW ValidationException(
                    "Значение '" + normalizedData[attribute.name] + 
                    "' для атрибута '" + attribute.name + "' уже существует")
            END IF
        END IF
    END FOR
    
    // Шаг 6: Создание объекта записи
    record = NEW Record(
        model: model,
        data: normalizedData AS JSON,
        version: 1,
        createdBy: userId
    )
    
    // Шаг 7: Сохранение в БД (транзакция)
    START TRANSACTION:
        savedRecord = SAVE record TO database
        IF error:
            ROLLBACK
            THROW DatabaseException("Ошибка при сохранении записи")
        END IF
    COMMIT TRANSACTION
    
    // Шаг 8: Преобразование в DTO
    response = CONVERT savedRecord TO RecordResponse
    
    // Шаг 9: Логирование
    LOG INFO("Record created: model=" + modelId + ", id=" + savedRecord.id)
    
    RETURN response
END FUNCTION

FUNCTION validateRecordData(data, attributes, modelId):
    errors = NEW List<ValidationError>()
    
    // Валидация 1: Проверка обязательных атрибутов
    FOR EACH attribute IN attributes:
        IF attribute.required IS TRUE:
            IF data[attribute.name] IS NULL OR data[attribute.name] IS EMPTY:
                errors.ADD(ValidationError(
                    field: attribute.name,
                    message: "Поле '" + attribute.name + "' обязательно для заполнения"
                ))
            END IF
        END IF
    END FOR
    
    // Валидация 2: Проверка типов данных
    FOR EACH attribute IN attributes:
        value = data[attribute.name]
        IF value IS NOT NULL:
            typeValidation = validateAttributeType(value, attribute)
            IF NOT typeValidation.isValid:
                errors.ADD(ValidationError(
                    field: attribute.name,
                    message: typeValidation.errorMessage
                ))
            END IF
        END IF
    END FOR
    
    // Валидация 3: Специфичные проверки по типам
    FOR EACH attribute IN attributes:
        value = data[attribute.name]
        IF value IS NOT NULL:
            IF attribute.type IS ENUM:
                enumError = validateEnumValue(value, attribute.enumValues)
                IF enumError IS NOT NULL:
                    errors.ADD(enumError)
                END IF
            ELSE IF attribute.type IS REFERENCE:
                referenceError = validateReference(value, attribute.referenceModelId)
                IF referenceError IS NOT NULL:
                    errors.ADD(referenceError)
                END IF
            ELSE IF attribute.type IS REFERENCE_ARRAY:
                arrayError = validateReferenceArray(value, attribute.referenceModelId)
                IF arrayError IS NOT NULL:
                    errors.ADD(arrayError)
                END IF
            ELSE IF attribute.type IS COMPOSITE:
                compositeError = validateComposite(value, attribute.compositeSchema)
                IF compositeError IS NOT NULL:
                    errors.ADD(compositeError)
                END IF
            END IF
        END IF
    END FOR
    
    // Валидация 4: Проверка правил валидации (regex, range, etc.)
    FOR EACH attribute IN attributes:
        value = data[attribute.name]
        IF value IS NOT NULL AND attribute.validationRules IS NOT NULL:
            rulesError = validateRules(value, attribute.validationRules)
            IF rulesError IS NOT NULL:
                errors.ADD(rulesError)
            END IF
        END IF
    END FOR
    
    // Формирование результата
    IF errors.length > 0:
        RETURN ValidationResult(isValid: false, errors: errors)
    ELSE:
        RETURN ValidationResult(isValid: true)
    END IF
END FUNCTION

FUNCTION validateAttributeType(value, attribute):
    SWITCH attribute.type:
        CASE STRING:
            IF typeof(value) IS NOT String:
                RETURN ValidationResult(
                    isValid: false,
                    errorMessage: "Значение должно быть строкой"
                )
            END IF
        CASE INTEGER:
            IF typeof(value) IS NOT Integer:
                RETURN ValidationResult(
                    isValid: false,
                    errorMessage: "Значение должно быть целым числом"
                )
            END IF
        CASE FLOAT:
            IF typeof(value) IS NOT Number:
                RETURN ValidationResult(
                    isValid: false,
                    errorMessage: "Значение должно быть числом"
                )
            END IF
        CASE BOOLEAN:
            IF typeof(value) IS NOT Boolean:
                RETURN ValidationResult(
                    isValid: false,
                    errorMessage: "Значение должно быть логическим (true/false)"
                )
            END IF
        CASE DATE:
            IF NOT isValidDate(value):
                RETURN ValidationResult(
                    isValid: false,
                    errorMessage: "Значение должно быть датой (YYYY-MM-DD)"
                )
            END IF
        CASE DATETIME:
            IF NOT isValidDateTime(value):
                RETURN ValidationResult(
                    isValid: false,
                    errorMessage: "Значение должно быть датой и временем (ISO 8601)"
                )
            END IF
        CASE REFERENCE:
            IF NOT isValidUUID(value):
                RETURN ValidationResult(
                    isValid: false,
                    errorMessage: "Значение должно быть валидным UUID"
                )
            END IF
        CASE REFERENCE_ARRAY:
            IF NOT Array.isArray(value):
                RETURN ValidationResult(
                    isValid: false,
                    errorMessage: "Значение должно быть массивом"
                )
            END IF
            FOR EACH item IN value:
                IF NOT isValidUUID(item):
                    RETURN ValidationResult(
                        isValid: false,
                        errorMessage: "Все элементы массива должны быть валидными UUID"
                    )
                END IF
            END FOR
        CASE COMPOSITE:
            IF typeof(value) IS NOT Object:
                RETURN ValidationResult(
                    isValid: false,
                    errorMessage: "Значение должно быть объектом"
                )
            END IF
        CASE ENUM:
            // Проверка выполняется в validateEnumValue
    END SWITCH
    
    RETURN ValidationResult(isValid: true)
END FUNCTION

FUNCTION validateEnumValue(value, enumValuesJson):
    TRY:
        enumArray = PARSE JSON enumValuesJson AS Array
        IF value NOT IN enumArray:
            RETURN ValidationError(
                field: "enum",
                message: "Значение '" + value + "' не входит в список допустимых: " + enumArray
            )
        END IF
    CATCH JSONParseException:
        RETURN ValidationError(
            field: "enum",
            message: "Ошибка парсинга enum значений"
        )
    END TRY
    
    RETURN NULL
END FUNCTION

FUNCTION validateReference(value, referenceModelId):
    // Проверка формата UUID
    IF NOT isValidUUID(value):
        RETURN ValidationError(
            field: "reference",
            message: "Reference ID должен быть валидным UUID"
        )
    END IF
    
    // Проверка существования записи
    referenceRecord = FIND record WHERE 
        model_id = referenceModelId AND 
        id = value
    IF referenceRecord DOES NOT EXIST:
        RETURN ValidationError(
            field: "reference",
            message: "Reference запись с ID " + value + " не найдена"
        )
    END IF
    
    RETURN NULL
END FUNCTION

FUNCTION validateReferenceArray(value, referenceModelId):
    IF NOT Array.isArray(value):
        RETURN ValidationError(
            field: "reference_array",
            message: "Значение должно быть массивом"
        )
    END IF
    
    FOR EACH item IN value:
        referenceError = validateReference(item, referenceModelId)
        IF referenceError IS NOT NULL:
            RETURN referenceError
        END IF
    END FOR
    
    RETURN NULL
END FUNCTION

FUNCTION validateComposite(value, compositeSchemaJson):
    TRY:
        schema = PARSE JSON compositeSchemaJson AS Object
        
        // Проверка обязательных полей схемы
        FOR EACH fieldName IN schema.keys:
            IF value[fieldName] IS NULL:
                RETURN ValidationError(
                    field: "composite." + fieldName,
                    message: "Поле '" + fieldName + "' обязательно в composite объекте"
                )
            END IF
        END FOR
        
        // Проверка типов полей
        FOR EACH fieldName IN schema.keys:
            expectedType = schema[fieldName]
            actualValue = value[fieldName]
            IF NOT matchesType(actualValue, expectedType):
                RETURN ValidationError(
                    field: "composite." + fieldName,
                    message: "Поле '" + fieldName + "' должно быть типа " + expectedType
                )
            END IF
        END FOR
    CATCH JSONParseException:
        RETURN ValidationError(
            field: "composite",
            message: "Ошибка парсинга composite схемы"
        )
    END TRY
    
    RETURN NULL
END FUNCTION

FUNCTION normalizeRecordData(data, attributes):
    normalized = NEW Map()
    
    FOR EACH attribute IN attributes:
        value = data[attribute.name]
        
        IF value IS NOT NULL:
            // Нормализация строк (trim)
            IF attribute.type IS STRING:
                normalized[attribute.name] = value.trim()
            // Нормализация чисел
            ELSE IF attribute.type IS INTEGER:
                normalized[attribute.name] = Integer.parseInt(value)
            ELSE IF attribute.type IS FLOAT:
                normalized[attribute.name] = Float.parseFloat(value)
            // Нормализация дат
            ELSE IF attribute.type IS DATE:
                normalized[attribute.name] = parseDate(value)
            ELSE IF attribute.type IS DATETIME:
                normalized[attribute.name] = parseDateTime(value)
            // Остальные типы без изменений
            ELSE:
                normalized[attribute.name] = value
            END IF
        END IF
    END FOR
    
    RETURN normalized
END FUNCTION
```

## Сложность
- Временная: O(n * m) где n - количество атрибутов, m - количество записей для проверки уникальности
- Пространственная: O(n) для хранения данных записи

## Примечания
- Транзакция гарантирует атомарность создания записи
- Валидация выполняется до сохранения в БД
- Проверка уникальности выполняется на уровне БД (UNIQUE constraint) и на уровне приложения
- Нормализация данных обеспечивает консистентность
