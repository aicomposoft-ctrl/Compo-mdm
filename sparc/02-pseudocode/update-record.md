# Псевдокод: Обновление записи в модели данных

## Связь со спецификацией
- Спецификация: [update-record.md](../01-specification/records/update-record.md)
- Функция: `RecordService.updateRecord()`

## Описание
Алгоритм обновления существующей записи в модели данных с валидацией данных согласно атрибутам модели и увеличением версии.

## Входные данные
- `modelId`: UUID - идентификатор модели
- `id`: UUID - идентификатор записи
- `request`: UpdateRecordRequest - новые данные записи
  - `data`: Map<String, Object> - JSON объект с данными записи
- `userId`: UUID - идентификатор пользователя

## Выходные данные
- `RecordResponse`: Обновленная запись с ID и метаданными

## Алгоритм

```
FUNCTION updateRecord(modelId, id, request, userId):
    // Шаг 1: Проверка существования записи
    record = FIND record WHERE id = id AND model_id = modelId
    IF record DOES NOT EXIST:
        THROW ResourceNotFoundException("Запись с ID " + id + " не найдена")
    END IF
    
    // Шаг 2: Проверка статуса записи (не должна быть удалена)
    IF record.status = 'deleted':
        THROW ResourceNotFoundException("Запись с ID " + id + " удалена")
    END IF
    
    // Шаг 3: Загрузка модели и атрибутов
    model = record.model
    attributes = GET all attributes WHERE model_id = modelId
    
    // Шаг 4: Получение текущих данных записи
    currentData = PARSE record.data AS JSON
    
    // Шаг 5: Объединение данных (для PATCH - только обновленные, для PUT - полная замена)
    updatedData = IF isPartialUpdate:
        MERGE currentData WITH request.data
    ELSE:
        request.data
    END IF
    
    // Шаг 6: Валидация данных записи
    validationResult = validateRecordData(updatedData, attributes, modelId, record.id)
    IF NOT validationResult.isValid:
        THROW ValidationException(validationResult.errors)
    END IF
    
    // Шаг 7: Нормализация данных
    normalizedData = normalizeRecordData(updatedData, attributes)
    
    // Шаг 8: Проверка уникальности для атрибутов с uniqueConstraint (исключая текущую запись)
    checkUniquenessForUpdate(normalizedData, attributes, modelId, record.id)
    
    // Шаг 9: Обновление объекта записи
    record.data = CONVERT normalizedData TO JSON
    record.version = record.version + 1
    record.updatedBy = userId
    
    // Шаг 10: Сохранение в БД (транзакция)
    START TRANSACTION:
        savedRecord = SAVE record TO database
        IF error:
            ROLLBACK
            THROW DatabaseException("Ошибка при обновлении записи")
        END IF
    COMMIT TRANSACTION
    
    // Шаг 11: Преобразование в DTO
    response = CONVERT savedRecord TO RecordResponse
    
    // Шаг 12: Логирование
    LOG INFO("Record updated: model=" + modelId + ", id=" + savedRecord.id + ", version=" + savedRecord.version)
    
    RETURN response
END FUNCTION

FUNCTION validateRecordData(data, attributes, modelId, currentRecordId):
    // Аналогично createRecord, но с исключением текущей записи для проверки уникальности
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
    
    // Валидация 2: Проверка типов данных (аналогично createRecord)
    // ... (то же самое, что в createRecord)
    
    IF errors.length > 0:
        RETURN ValidationResult(isValid: false, errors: errors)
    ELSE:
        RETURN ValidationResult(isValid: true)
    END IF
END FUNCTION

FUNCTION checkUniquenessForUpdate(data, attributes, modelId, currentRecordId):
    // Проверка уникальности для атрибутов с uniqueConstraint
    // Исключаем текущую запись из проверки
    FOR EACH attribute IN attributes:
        IF attribute.uniqueConstraint IS TRUE:
            value = data[attribute.name]
            IF value IS NOT NULL:
                existingRecord = FIND record WHERE 
                    model_id = modelId AND 
                    data->>attribute.name = value AND
                    id != currentRecordId AND
                    status != 'deleted'
                IF existingRecord EXISTS:
                    THROW ValidationException(
                        "Значение '" + value + 
                        "' для атрибута '" + attribute.name + "' уже существует")
                END IF
            END IF
        END IF
    END FOR
END FUNCTION
```

## Сложность
- Временная: O(n * m) где n - количество атрибутов, m - количество записей для проверки уникальности
- Пространственная: O(n) для хранения данных записи

## Примечания
- Транзакция гарантирует атомарность обновления записи
- Версия увеличивается автоматически при каждом обновлении
- Проверка уникальности исключает текущую запись
- Проверка статуса записи предотвращает обновление удаленных записей
