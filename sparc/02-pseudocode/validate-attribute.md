# Псевдокод: Валидация атрибута модели

## Связь со спецификацией
- Спецификация: [create-model.md](../01-specification/models/create-model.md)
- Функция: `ModelService.validateAttribute()`

## Описание
Алгоритм валидации атрибута модели с учетом типа и специфичных требований.

## Входные данные
- `attribute`: CreateAttributeRequest - данные атрибута
- `modelId`: UUID - идентификатор модели

## Выходные данные
- `ValidationResult`: Результат валидации с флагом и сообщением об ошибке

## Алгоритм

```
FUNCTION validateAttribute(attribute, modelId):
    errors = NEW List<String>()
    
    // Валидация 1: Название атрибута
    IF attribute.name IS NULL OR attribute.name.trim() IS EMPTY:
        errors.ADD("Название атрибута обязательно для заполнения")
    ELSE IF attribute.name.trim().length < 1:
        errors.ADD("Название атрибута не может быть пустым")
    ELSE IF attribute.name.trim().length > 255:
        errors.ADD("Название атрибута не должно превышать 255 символов")
    END IF
    
    // Валидация 2: Тип атрибута
    IF attribute.type IS NULL:
        errors.ADD("Тип атрибута обязателен для выбора")
    END IF
    
    // Валидация 3: Уникальность имени в рамках модели
    IF modelId IS NOT NULL:
        existingAttribute = FIND attribute WHERE model_id = modelId AND name = attribute.name
        IF existingAttribute EXISTS:
            errors.ADD("Атрибут с названием '" + attribute.name + "' уже существует в модели")
        END IF
    END IF
    
    // Валидация 4: Специфичные требования для типов
    IF attribute.type IS NOT NULL:
        // Валидация для REFERENCE и REFERENCE_ARRAY
        IF attribute.type IS REFERENCE OR attribute.type IS REFERENCE_ARRAY:
            IF attribute.referenceModelId IS NULL OR attribute.referenceModelId IS EMPTY:
                errors.ADD("Для типа " + attribute.type + " необходимо указать referenceModelId")
            ELSE:
                // Проверка формата UUID
                IF NOT isValidUUID(attribute.referenceModelId):
                    errors.ADD("ID модели должен быть валидным UUID")
                END IF
            END IF
        END IF
        
        // Валидация для ENUM
        IF attribute.type IS ENUM:
            IF attribute.enumValues IS NULL OR attribute.enumValues.trim() IS EMPTY:
                errors.ADD("Для типа ENUM необходимо указать значения (JSON массив)")
            ELSE:
                TRY:
                    enumArray = PARSE JSON attribute.enumValues AS Array
                    IF NOT Array.isArray(enumArray):
                        errors.ADD("Значения enum должны быть массивом")
                    ELSE IF enumArray.length = 0:
                        errors.ADD("Массив enum должен содержать хотя бы одно значение")
                    ELSE:
                        // Проверка, что все элементы - строки
                        FOR EACH value IN enumArray:
                            IF typeof(value) IS NOT String:
                                errors.ADD("Все значения enum должны быть строками")
                                BREAK
                            END IF
                        END FOR
                    END IF
                CATCH JSONParseException AS e:
                    errors.ADD("Неверный формат JSON. Ожидается массив: [\"value1\", \"value2\"]")
                END TRY
            END IF
        END IF
        
        // Валидация для COMPOSITE
        IF attribute.type IS COMPOSITE:
            IF attribute.compositeSchema IS NULL OR attribute.compositeSchema.trim() IS EMPTY:
                errors.ADD("Для типа COMPOSITE необходимо указать схему (JSON объект)")
            ELSE:
                TRY:
                    schemaObject = PARSE JSON attribute.compositeSchema AS Object
                    IF typeof(schemaObject) IS NOT Object OR Array.isArray(schemaObject):
                        errors.ADD("Схема composite должна быть объектом")
                    ELSE IF Object.keys(schemaObject).length = 0:
                        errors.ADD("Схема composite не может быть пустой")
                    END IF
                CATCH JSONParseException AS e:
                    errors.ADD("Неверный формат JSON. Ожидается объект: {\"field1\": \"string\"}")
                END TRY
            END IF
        END IF
        
        // Валидация единиц измерения для числовых типов
        IF attribute.type IS INTEGER OR attribute.type IS FLOAT:
            IF attribute.unit IS NOT NULL AND attribute.unit.length > 50:
                errors.ADD("Единицы измерения не должны превышать 50 символов")
            END IF
        END IF
    END IF
    
    // Формирование результата
    IF errors.length > 0:
        errorMessage = JOIN errors WITH "; "
        RETURN ValidationResult(isValid: false, errorMessage: errorMessage, errors: errors)
    ELSE:
        RETURN ValidationResult(isValid: true)
    END IF
END FUNCTION

FUNCTION isValidUUID(str):
    uuidRegex = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i
    RETURN uuidRegex.test(str)
END FUNCTION
```

## Сложность
- Временная: O(n) где n - количество значений в enum (если применимо)
- Пространственная: O(1)

## Примечания
- Валидация выполняется до сохранения в БД
- Все ошибки собираются и возвращаются вместе
- UUID валидация использует стандартный формат RFC 4122
- JSON валидация выполняется с обработкой исключений
