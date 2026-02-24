# SPARC Phase 2: Pseudocode

## Цель фазы

Алгоритмическое проектирование перед написанием кода. Определение логики, структур данных и алгоритмов.

## Когда использовать

Псевдокод пишется для:
- Сложных алгоритмов
- Бизнес-логики
- Алгоритмов валидации
- Алгоритмов дедупликации
- Сложных трансформаций данных

## Формат псевдокода

### Базовый синтаксис

```
FUNCTION functionName(parameters):
    // Комментарий
    IF condition:
        DO something
    ELSE:
        DO something else
    END IF
    
    FOR EACH item IN collection:
        PROCESS item
    END FOR
    
    RETURN result
END FUNCTION
```

### Примеры конструкций

**Условия:**
```
IF condition:
    // код
ELSE IF otherCondition:
    // код
ELSE:
    // код
END IF
```

**Циклы:**
```
FOR EACH item IN collection:
    PROCESS item
END FOR

WHILE condition:
    DO something
END WHILE
```

**Транзакции:**
```
START TRANSACTION
    // операции
    IF error:
        ROLLBACK
        RETURN error
    END IF
COMMIT TRANSACTION
```

**Обработка ошибок:**
```
TRY:
    DO something
CATCH error:
    HANDLE error
    RETURN error
END TRY
```

## Структура файла псевдокода

```markdown
# Псевдокод: [Название алгоритма]

## Связь со спецификацией
- Спецификация: [Ссылка]
- Функция: [Название функции]

## Описание
[Описание алгоритма]

## Входные данные
- [Параметр 1]: [Тип] - [Описание]
- [Параметр 2]: [Тип] - [Описание]

## Выходные данные
- [Результат]: [Тип] - [Описание]

## Алгоритм

FUNCTION algorithmName(parameters):
    // Алгоритм
END FUNCTION

## Сложность
- Временная: O(n)
- Пространственная: O(1)

## Примечания
[Дополнительные заметки]
```

## Примеры

### Пример 1: Создание модели данных

```
FUNCTION createModel(modelData):
    // Валидация входных данных
    IF NOT validateModelData(modelData):
        RETURN error("Invalid model data")
    END IF
    
    // Проверка уникальности имени
    existingModel = FIND model WHERE name = modelData.name
    IF existingModel EXISTS:
        RETURN error("Model already exists")
    END IF
    
    // Валидация атрибутов
    FOR EACH attribute IN modelData.attributes:
        IF NOT validateAttribute(attribute):
            RETURN error("Invalid attribute: " + attribute.name)
        END IF
    END FOR
    
    // Создание модели
    model = NEW Model(
        name: modelData.name,
        description: modelData.description,
        attributes: modelData.attributes,
        relationships: modelData.relationships
    )
    
    // Сохранение в БД
    START TRANSACTION
        savedModel = SAVE model TO database
        IF error:
            ROLLBACK
            RETURN error("Failed to save model")
        END IF
    COMMIT TRANSACTION
    
    // Публикация события
    PUBLISH event("model.created", savedModel)
    
    RETURN savedModel
END FUNCTION
```

### Пример 2: Дедупликация записей

```
FUNCTION findDuplicates(record, model):
    // Получить все записи модели
    allRecords = GET all records WHERE model_id = model.id
    
    // Вычислить схожесть для каждой записи
    candidates = []
    FOR EACH otherRecord IN allRecords:
        similarity = CALCULATE similarity(record, otherRecord)
        IF similarity > THRESHOLD:
            ADD (otherRecord, similarity) TO candidates
        END IF
    END FOR
    
    // Сортировать по схожести
    SORT candidates BY similarity DESC
    
    RETURN candidates
END FUNCTION

FUNCTION calculateSimilarity(record1, record2):
    totalScore = 0
    totalWeight = 0
    
    FOR EACH attribute IN model.attributes:
        value1 = record1.data[attribute.name]
        value2 = record2.data[attribute.name]
        
        IF value1 IS NULL OR value2 IS NULL:
            CONTINUE
        END IF
        
        // Вычислить схожесть для атрибута
        attributeSimilarity = COMPARE value1 AND value2
        
        // Учесть вес атрибута
        weight = attribute.duplicationWeight OR 1.0
        totalScore = totalScore + (attributeSimilarity * weight)
        totalWeight = totalWeight + weight
    END FOR
    
    IF totalWeight = 0:
        RETURN 0
    END IF
    
    RETURN totalScore / totalWeight
END FUNCTION
```

## Валидация псевдокода

Перед переходом к коду проверьте:
- [ ] Алгоритм покрывает все случаи из спецификации
- [ ] Обработаны все edge cases
- [ ] Учтена обработка ошибок
- [ ] Алгоритм эффективен (сложность)
- [ ] Алгоритм понятен команде

## Связь с другими фазами

- **Specification** → **Pseudocode**: Алгоритм реализует требования
- **Pseudocode** → **Architecture**: Алгоритм определяет интерфейсы
- **Pseudocode** → **Refinement**: Код реализует алгоритм

---

**Статус**: В процессе  
**Последнее обновление**: 2025-01-27
