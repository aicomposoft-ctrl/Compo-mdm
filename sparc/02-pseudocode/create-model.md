# Псевдокод: Создание модели данных

## Связь со спецификацией
- Спецификация: [create-model.md](../01-specification/models/create-model.md)
- Функция: `ModelService.createModel()`

## Описание
Алгоритм создания новой модели данных с валидацией и обработкой атрибутов.

## Входные данные
- `request`: CreateModelRequest - данные модели
  - `name`: String - название модели (обязательно)
  - `description`: String - описание (опционально)
  - `attributes`: List<CreateAttributeRequest> - список атрибутов
- `userId`: UUID - идентификатор пользователя

## Выходные данные
- `ModelResponse`: Созданная модель с ID и метаданными

## Алгоритм

```
FUNCTION createModel(request, userId):
    // Шаг 1: Валидация входных данных
    IF request.name IS NULL OR request.name.trim() IS EMPTY:
        THROW ValidationException("Название модели обязательно")
    END IF
    
    IF request.name.length < 2 OR request.name.length > 255:
        THROW ValidationException("Название должно быть от 2 до 255 символов")
    END IF
    
    // Шаг 2: Проверка уникальности имени модели
    existingModel = FIND model WHERE name = request.name AND tenant_id = NULL
    IF existingModel EXISTS:
        THROW ValidationException("Модель с названием '" + request.name + "' уже существует")
    END IF
    
    // Шаг 3: Создание объекта модели
    model = NEW Model(
        name: request.name,
        description: request.description,
        version: 1,
        createdBy: userId,
        attributes: NEW ArrayList()
    )
    
    // Шаг 4: Валидация и создание атрибутов
    IF request.attributes IS NOT NULL:
        FOR EACH attrRequest IN request.attributes:
            // Валидация атрибута
            validationResult = validateAttribute(attrRequest, model.id)
            IF NOT validationResult.isValid:
                THROW ValidationException(validationResult.errorMessage)
            END IF
            
            // Создание атрибута
            attribute = NEW Attribute(
                model: model,
                name: attrRequest.name,
                type: attrRequest.type,
                required: attrRequest.required,
                uniqueConstraint: attrRequest.uniqueConstraint,
                unit: attrRequest.unit
            )
            
            // Обработка специфичных типов
            IF attrRequest.type IS REFERENCE OR attrRequest.type IS REFERENCE_ARRAY:
                IF attrRequest.referenceModelId IS NULL:
                    THROW ValidationException("Для типа Reference необходимо указать referenceModelId")
                END IF
                
                referenceModel = FIND model WHERE id = attrRequest.referenceModelId
                IF referenceModel DOES NOT EXIST:
                    THROW ResourceNotFoundException("Reference модель не найдена")
                END IF
                
                attribute.referenceModel = referenceModel
            END IF
            
            IF attrRequest.type IS ENUM:
                IF attrRequest.enumValues IS NULL OR attrRequest.enumValues IS EMPTY:
                    THROW ValidationException("Для типа ENUM необходимо указать enumValues")
                END IF
                
                // Валидация JSON
                TRY:
                    enumArray = PARSE JSON attrRequest.enumValues AS Array
                    IF enumArray.length = 0:
                        THROW ValidationException("Массив enum должен содержать хотя бы одно значение")
                    END IF
                CATCH JSONParseException:
                    THROW ValidationException("Неверный формат JSON для enum")
                END TRY
                
                attribute.enumValues = attrRequest.enumValues
            END IF
            
            IF attrRequest.type IS COMPOSITE:
                IF attrRequest.compositeSchema IS NULL OR attrRequest.compositeSchema IS EMPTY:
                    THROW ValidationException("Для типа COMPOSITE необходимо указать compositeSchema")
                END IF
                
                // Валидация JSON
                TRY:
                    schemaObject = PARSE JSON attrRequest.compositeSchema AS Object
                CATCH JSONParseException:
                    THROW ValidationException("Неверный формат JSON для composite schema")
                END TRY
                
                attribute.compositeSchema = attrRequest.compositeSchema
            END IF
            
            // Добавление атрибута в коллекцию модели
            model.attributes.ADD(attribute)
        END FOR
    END IF
    
    // Шаг 5: Сохранение в БД (транзакция)
    START TRANSACTION:
        savedModel = SAVE model TO database
        IF error:
            ROLLBACK
            THROW DatabaseException("Ошибка при сохранении модели")
        END IF
    COMMIT TRANSACTION
    
    // Шаг 6: Преобразование в DTO
    response = CONVERT savedModel TO ModelResponse
    
    // Шаг 7: Логирование
    LOG INFO("Model created: " + savedModel.name + " (id: " + savedModel.id + ")")
    
    RETURN response
END FUNCTION

FUNCTION validateAttribute(attrRequest, modelId):
    // Проверка названия атрибута
    IF attrRequest.name IS NULL OR attrRequest.name.trim() IS EMPTY:
        RETURN ValidationResult(isValid: false, errorMessage: "Название атрибута обязательно")
    END IF
    
    IF attrRequest.name.length > 255:
        RETURN ValidationResult(isValid: false, errorMessage: "Название атрибута не должно превышать 255 символов")
    END IF
    
    // Проверка уникальности имени атрибута в рамках модели
    existingAttribute = FIND attribute WHERE model_id = modelId AND name = attrRequest.name
    IF existingAttribute EXISTS:
        RETURN ValidationResult(isValid: false, errorMessage: "Атрибут с таким названием уже существует")
    END IF
    
    // Проверка типа
    IF attrRequest.type IS NULL:
        RETURN ValidationResult(isValid: false, errorMessage: "Тип атрибута обязателен")
    END IF
    
    RETURN ValidationResult(isValid: true)
END FUNCTION
```

## Сложность
- Временная: O(n) где n - количество атрибутов
- Пространственная: O(n) для хранения атрибутов

## Примечания
- Транзакция гарантирует атомарность создания модели и атрибутов
- Валидация выполняется до сохранения в БД
- Каскадное сохранение атрибутов через JPA `CascadeType.ALL`
- Используется `orphanRemoval = true` для автоматического удаления атрибутов при удалении модели
