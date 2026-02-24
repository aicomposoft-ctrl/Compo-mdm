# SPARC Phase 4: Refinement (TDD циклы)

## Цель фазы

Итеративная разработка через Test-Driven Development (TDD) циклы: Red → Green → Refactor.

## TDD Процесс

### 1. Red (Красный)
Написать тест, который падает. Тест описывает желаемое поведение.

### 2. Green (Зеленый)
Написать минимальный код, чтобы тест прошел.

### 3. Refactor (Рефакторинг)
Улучшить код, сохраняя зеленые тесты.

## Структура тестов

### Unit Tests (Модульные тесты)
Тестируют отдельные компоненты в изоляции.

**Расположение**: `src/backend/mdm-core/src/test/java/com/compo/mdm/service/`

**Примеры**:
- `ModelServiceTest` - тесты сервиса моделей
- `AttributeServiceTest` - тесты сервиса атрибутов
- `ValidationServiceTest` - тесты валидации

### Integration Tests (Интеграционные тесты)
Тестируют взаимодействие компонентов.

**Расположение**: `src/backend/mdm-core/src/test/java/com/compo/mdm/controller/`

**Примеры**:
- `ModelControllerTest` - тесты REST API
- `RecordControllerTest` - тесты API записей

### Test Coverage (Покрытие тестами)

Целевое покрытие:
- **Unit tests**: > 80%
- **Integration tests**: > 70%
- **Critical paths**: 100%

## TDD Циклы для Create Model

### Цикл 1: Создание модели без атрибутов

**Red**:
```java
@Test
void shouldCreateModelWithoutAttributes() {
    CreateModelRequest request = CreateModelRequest.builder()
            .name("Product")
            .build();
    
    var response = modelService.createModel(request, userId);
    
    assertThat(response.getName()).isEqualTo("Product");
    assertThat(response.getId()).isNotNull();
}
```

**Green**:
```java
public ModelResponse createModel(CreateModelRequest request, UUID userId) {
    Model model = Model.builder()
            .name(request.getName())
            .version(1)
            .createdBy(userId)
            .build();
    model = modelRepository.save(model);
    return toModelResponse(model);
}
```

**Refactor**: Добавлена валидация, обработка ошибок.

### Цикл 2: Валидация названия модели

**Red**:
```java
@Test
void shouldThrowExceptionWhenNameIsEmpty() {
    CreateModelRequest request = CreateModelRequest.builder()
            .name("")
            .build();
    
    assertThatThrownBy(() -> modelService.createModel(request, userId))
            .isInstanceOf(ValidationException.class);
}
```

**Green**: Добавлена проверка на пустое имя.

**Refactor**: Вынесена валидация в отдельный метод.

### Цикл 3: Создание модели с атрибутами

**Red**:
```java
@Test
void shouldCreateModelWithAttributes() {
    List<CreateAttributeRequest> attributes = ...;
    CreateModelRequest request = CreateModelRequest.builder()
            .name("Product")
            .attributes(attributes)
            .build();
    
    var response = modelService.createModel(request, userId);
    
    assertThat(response.getAttributes()).hasSize(2);
}
```

**Green**: Добавлена обработка атрибутов.

**Refactor**: Вынесена валидация атрибутов в отдельный метод.

## Edge Cases (Граничные случаи)

### Тесты для edge cases:

1. **Пустые значения**:
   - Пустое название модели
   - Пустое название атрибута
   - Null значения

2. **Дубликаты**:
   - Дубликат названия модели
   - Дубликат названия атрибута в модели

3. **Валидация типов**:
   - REFERENCE без referenceModelId
   - ENUM без enumValues
   - COMPOSITE без compositeSchema
   - Невалидный JSON для enum/composite

4. **Граничные значения**:
   - Название модели = 1 символ
   - Название модели = 255 символов
   - Название модели > 255 символов

5. **Специфичные типы**:
   - REFERENCE с несуществующей моделью
   - ENUM с невалидным JSON
   - COMPOSITE с невалидным JSON

## Запуск тестов

```bash
# Все тесты
mvn test

# Только unit тесты
mvn test -Dtest=*ServiceTest

# Только integration тесты
mvn test -Dtest=*ControllerTest

# С покрытием
mvn test jacoco:report
```

## Статус тестирования

### ✅ Выполнено

- [x] ModelServiceTest - unit тесты для сервиса моделей
- [x] ModelControllerTest - integration тесты для API
- [x] Валидация названия модели
- [x] Валидация атрибутов
- [x] Edge cases для создания модели

### 🚧 В процессе

- [ ] Тесты для валидации enum значений
- [ ] Тесты для валидации composite схем
- [ ] Тесты для reference моделей
- [ ] Тесты производительности

### 📋 Планируется

- [ ] Тесты для таксономий
- [ ] Тесты для иерархий
- [ ] Тесты для записей (records)
- [ ] E2E тесты

---

**Последнее обновление**: 2026-01-15
