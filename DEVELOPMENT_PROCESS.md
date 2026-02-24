# Процесс разработки MDM системы

## Методология: SPARC

Разработка ведется по методологии **SPARC** (Specification, Pseudocode, Architecture, Refinement, Completion), которая обеспечивает структурированный подход к разработке с сохранением контекста.

## Структура проекта

```
MDM/
├── sparc/                          # SPARC методология
│   ├── 01-specification/          # Фаза 1: Спецификации
│   ├── 02-pseudocode/             # Фаза 2: Псевдокод
│   ├── 03-architecture/          # Фаза 3: Архитектура
│   ├── 04-refinement/             # Фаза 4: TDD циклы
│   └── 05-completion/            # Фаза 5: Завершение
├── docs/                          # Документация
│   ├── architecture/             # Архитектурные решения
│   └── api/                       # API документация
├── src/                           # Исходный код
│   ├── backend/                   # Backend сервисы
│   └── frontend/                  # Frontend приложение
├── tests/                         # Тесты
├── PRD.md                         # Product Requirements Document
├── ARCHITECTURE.md                # Архитектура системы
├── TECH_STACK.md                  # Технологический стек
└── DEVELOPMENT_PROCESS.md         # Этот документ
```

## Фазы SPARC

### Фаза 1: Specification (Спецификация)

**Цель**: Детальное определение требований и критериев приемки.

**Процесс:**
1. Анализ требований из PRD
2. Создание детальных спецификаций
3. Определение user stories
4. Определение критериев приемки
5. Идентификация edge cases

**Артефакты:**
- Детальные спецификации функций
- User stories с критериями приемки
- Список edge cases
- Тестовые сценарии

**Где хранить:**
- `sparc/01-specification/` - все спецификации
- Каждая функция в отдельном файле

**Пример структуры:**
```
sparc/01-specification/
├── models/
│   ├── create-model.md
│   ├── update-model.md
│   └── delete-model.md
├── records/
│   ├── create-record.md
│   ├── search-records.md
│   └── update-record.md
└── integrations/
    ├── rest-api.md
    └── kafka-events.md
```

### Фаза 2: Pseudocode (Псевдокод)

**Цель**: Алгоритмическое проектирование перед кодированием.

**Процесс:**
1. Проектирование алгоритмов
2. Определение структур данных
3. Проектирование API
4. Валидация подхода

**Артефакты:**
- Псевдокод алгоритмов
- Структуры данных
- API дизайн
- Алгоритмы валидации

**Где хранить:**
- `sparc/02-pseudocode/` - все алгоритмы

**Пример:**
```markdown
# Алгоритм создания модели данных

FUNCTION createModel(modelData):
    // Валидация входных данных
    IF NOT validateModelData(modelData):
        RETURN error("Invalid model data")
    
    // Проверка уникальности имени
    IF modelExists(modelData.name):
        RETURN error("Model already exists")
    
    // Создание модели
    model = Model(
        name: modelData.name,
        attributes: modelData.attributes,
        relationships: modelData.relationships
    )
    
    // Сохранение в БД
    savedModel = saveToDatabase(model)
    
    // Публикация события
    publishEvent("model.created", savedModel)
    
    RETURN savedModel
END FUNCTION
```

### Фаза 3: Architecture (Архитектура)

**Цель**: Проектирование архитектуры системы и компонентов.

**Процесс:**
1. Проектирование компонентов
2. Определение интерфейсов
3. Проектирование БД схем
4. Проектирование интеграций

**Артефакты:**
- Диаграммы компонентов
- Схемы БД
- API спецификации (OpenAPI)
- Диаграммы последовательности

**Где хранить:**
- `sparc/03-architecture/` - архитектурные решения
- `docs/architecture/` - детальная архитектура

### Фаза 4: Refinement (Уточнение) - TDD циклы

**Цель**: Разработка через тестирование (TDD).

**Процесс (TDD цикл):**
1. **Red**: Написать падающий тест
2. **Green**: Написать минимальный код для прохождения теста
3. **Refactor**: Улучшить код, сохраняя тесты зелеными
4. Повторить

**Артефакты:**
- Unit тесты
- Integration тесты
- Реализация функций
- Рефакторинг

**Где хранить:**
- `src/backend/` - код
- `tests/` - тесты
- `sparc/04-refinement/` - заметки по рефакторингу

**Пример TDD цикла:**
```java
// 1. RED: Написать тест
@Test
void shouldCreateModel() {
    ModelRequest request = new ModelRequest("Product", ...);
    Model model = modelService.createModel(request);
    
    assertThat(model.getName()).isEqualTo("Product");
    assertThat(model.getId()).isNotNull();
}

// 2. GREEN: Минимальная реализация
public Model createModel(ModelRequest request) {
    Model model = new Model();
    model.setName(request.getName());
    return modelRepository.save(model);
}

// 3. REFACTOR: Улучшить
public Model createModel(ModelRequest request) {
    validateModelRequest(request);
    Model model = ModelMapper.toModel(request);
    Model saved = modelRepository.save(model);
    eventPublisher.publish(new ModelCreatedEvent(saved));
    return saved;
}
```

### Фаза 5: Completion (Завершение)

**Цель**: Завершение и документация.

**Процесс:**
1. Финальное тестирование
2. Документация
3. Code review
4. Деплой
5. Мониторинг

**Артефакты:**
- Полная документация
- Deployment guides
- Runbooks
- Метрики

**Где хранить:**
- `sparc/05-completion/` - финальные артефакты
- `docs/` - документация

## Сохранение контекста

### Проблема
При разработке сложных систем легко потерять контекст:
- Почему было принято решение?
- Какие альтернативы рассматривались?
- Какие были проблемы и как они решались?

### Решение

#### 1. Architecture Decision Records (ADR)

**Формат:**
```markdown
# ADR-001: Выбор PostgreSQL как основной БД

## Статус
Принято

## Контекст
Нужна надежная реляционная БД для мастер-данных.

## Решение
Использовать PostgreSQL 15+.

## Последствия
- Положительные: Надежность, JSONB поддержка
- Отрицательные: Требует администрирования
```

**Где хранить:**
- `docs/architecture/decisions/` - все ADR

#### 2. Контекстные комментарии в коде

```java
/**
 * Используем JSONB для хранения гибкой структуры данных.
 * 
 * Решение принято в ADR-005.
 * Альтернативы: EAV модель (отклонена из-за производительности)
 * 
 * @see docs/architecture/decisions/adr-005.md
 */
@Column(name = "data", columnDefinition = "jsonb")
private JsonNode data;
```

#### 3. Документация в каждом PR

Каждый Pull Request должен содержать:
- Описание изменений
- Ссылки на связанные issues
- Ссылки на спецификации
- Обоснование решений

#### 4. Ведение лога разработки

**Формат:**
```markdown
# Development Log

## 2025-01-27
- Начата разработка модели данных
- Принято решение использовать JSONB (ADR-005)
- Проблема: Производительность запросов к JSONB
- Решение: Добавлены GIN индексы

## 2025-01-28
- Реализован CRUD для моделей
- Обнаружена проблема с версионированием
- Решение: Использовать отдельную таблицу для версий
```

**Где хранить:**
- `sparc/04-refinement/dev-log.md`

## Workflow разработки

### 1. Создание задачи

1. Создать issue в GitHub/GitLab
2. Привязать к спецификации из `sparc/01-specification/`
3. Добавить критерии приемки
4. Назначить на спринт

### 2. Разработка

1. **Specification**: Изучить спецификацию
2. **Pseudocode**: Написать псевдокод (если сложная логика)
3. **Architecture**: Спроектировать компоненты
4. **Refinement**: TDD циклы
   - Red: Тест
   - Green: Код
   - Refactor: Улучшение
5. **Completion**: Документация, review

### 3. Code Review

**Чеклист:**
- [ ] Код соответствует спецификации
- [ ] Тесты покрывают функциональность
- [ ] Нет технического долга
- [ ] Документация обновлена
- [ ] ADR создан (если новое решение)

### 4. Деплой

1. Merge в main
2. Автоматический build
3. Автоматические тесты
4. Деплой в staging
5. E2E тесты
6. Деплой в production (после approval)

## Инструменты для сохранения контекста

### 1. Cursor AI

Использование AI для:
- Генерации кода по спецификациям
- Рефакторинга
- Документирования
- Поиска в кодовой базе

### 2. Git Hooks

**Pre-commit hook:**
- Проверка линтера
- Проверка тестов
- Проверка коммит-сообщений (Conventional Commits)

### 3. Documentation as Code

- Markdown файлы в репозитории
- Автоматическая генерация API docs
- Автоматическая генерация архитектурных диаграмм

### 4. Issue Tracking

- GitHub Issues / GitLab Issues
- Связь issues с кодом
- Связь issues с спецификациями

## Метрики процесса

### Технические метрики
- Code coverage: > 80%
- Test execution time: < 10 минут
- Build time: < 5 минут
- Time to deploy: < 30 минут

### Процессные метрики
- Cycle time: Время от создания задачи до деплоя
- Lead time: Время от идеи до production
- Throughput: Количество задач в спринте

## Best Practices

### 1. Всегда начинать со спецификации
Не писать код без понимания требований.

### 2. Документировать решения
Если решение не очевидно - создать ADR.

### 3. Писать тесты сначала
TDD помогает лучше понять требования.

### 4. Рефакторить постоянно
Технический долг накапливается быстро.

### 5. Делиться знаниями
Code review, документация, обсуждения.

## Интеграция с SPARC

### Связь фаз

```
Specification → Pseudocode → Architecture → Refinement → Completion
     ↓              ↓            ↓             ↓            ↓
  Требования    Алгоритмы    Компоненты    Код + Тесты  Документация
```

### Итеративность

Каждая фаза может быть итеративной:
- Уточнение спецификации после псевдокода
- Изменение архитектуры после рефакторинга
- Дополнение документации

---

**Версия**: 1.0  
**Дата**: 2025-01-27
