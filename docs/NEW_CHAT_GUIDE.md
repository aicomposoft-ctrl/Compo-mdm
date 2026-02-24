# Инструкция для нового чата

## Быстрый старт

Если ты начинаешь новый чат для работы над MDM проектом, выполни следующие шаги:

### 1. Прочитай ключевые файлы

Попроси ассистента прочитать эти файлы для понимания контекста:

#### Общая информация
```
README.md                          # Общая информация о проекте
PRD.md                             # Product Requirements Document
```

#### План разработки и методология
```
MVP_PLAN.md                        # План MVP (8 месяцев, фазы, спринты)
docs/DEVELOPMENT_PLAN.md           # Краткий обзор плана разработки
DEVELOPMENT_PROCESS.md             # Методология SPARC (детально)
SPRINT_RECORDS_STATUS.md            # Статус спринтов
PROJECT_STATUS.md                  # Текущий статус проекта
```

#### RFI (требования)
```
RFI_PARTS/RFI_01_Overview.md
RFI_PARTS/RFI_02_Change_Management.md
RFI_PARTS/RFI_02_Master_Data_Management.md
RFI_PARTS/RFI_02_Reference_Data_Management.md
RFI_PARTS/RFI_02_User_Interface.md
RFI_PARTS/RFI_03_Technical_Requirements.md
RFI_PARTS/RFI_04_Implementation.md
RFI_PARTS/RFI_05_Support.md
RFI_PARTS/RFI_06_Cost.md
RFI_PARTS/RFI_07_DevPlatform.md
```

#### Архитектура и текущая работа
```
docs/ARCHITECTURE.md               # Детальная архитектура текущей реализации
docs/LOW_CODE_VISUAL_EDITOR.md     # Описание визуального редактора моделей
docs/DECISIONS.md                  # Архитектурные решения (ADR)
docs/TODO_VISUAL_EDITOR.md         # План разработки визуального редактора
```

### 2. Узнай текущее состояние

Спроси ассистента:
- "Какой текущий статус разработки? Что уже реализовано?"
- "На каком спринте мы находимся?"
- "Какая текущая задача по визуальному редактору?"
- "Есть ли какие-то известные проблемы?"

### 3. Продолжай разработку

**Важно:** Мы работаем по методологии **SPARC**:
- Specification (Спецификация)
- Pseudocode (Псевдокод)
- Architecture (Архитектура)
- Refinement (TDD циклы)
- Completion (Завершение)

Скажи ассистенту:
- "Продолжаем разработку визуального редактора по методологии SPARC. Следующий шаг: [название задачи из TODO]"
- Например: "Делаем компонент AttributeLibrary (следующий пункт из docs/TODO_VISUAL_EDITOR.md)"

## Структура проекта

### Backend
- **Путь:** `src/backend/mdm-core/`
- **Технологии:** Spring Boot 3.2.0, Java 17, PostgreSQL, Flyway
- **Порт:** `http://localhost:8080`
- **Запуск:** `cd src/backend/mdm-core; mvn spring-boot:run`

### Frontend
- **Путь:** `src/frontend/mdm-ui/`
- **Технологии:** React 18, TypeScript, Vite, React Flow, Zustand
- **Порт:** `http://localhost:3000`
- **Запуск:** `cd src/frontend/mdm-ui; npm run dev`

## Текущая задача

**Визуальный Low-Code редактор моделей данных**

**Спринт:** 19-20 (из плана MVP)

**Методология:** SPARC - Фазы 1-3 ✅, Фаза 4 (Refinement) 🚧, Фаза 5 (Completion) ⏳

### Что сделано:
- ✅ Backend API для визуального редактора (`ModelVisualService`, `AttributeTemplateService`)
- ✅ База данных (таблицы `model_layouts`, `attribute_templates`)
- ✅ Frontend: базовая страница редактора с React Flow
- ✅ Drag-and-drop из AttributeToolbox на холст

### Что в процессе:
- 🚧 AttributeLibrary - компонент для работы с шаблонами атрибутов
- 🚧 PropertiesPanel - панель свойств для редактирования атрибутов
- 🚧 Сохранение layout на backend

**Детальный план:** см. `docs/TODO_VISUAL_EDITOR.md`

## Команды запуска

### Backend (Windows PowerShell)
```powershell
cd src/backend/mdm-core
$env:SPRING_PROFILES_ACTIVE="local"
..\..\..\apache-maven-3.9.12\bin\mvn.cmd spring-boot:run
```

### Frontend
```powershell
cd src/frontend/mdm-ui
npm run dev
```

## Важные моменты

1. **Методология:** Разработка ведется по методологии SPARC (Specification, Pseudocode, Architecture, Refinement, Completion)

2. **Тестирование:** Все backend сервисы покрыты unit тестами. Перед коммитом запускай `mvn test`

3. **Миграции БД:** Используется Flyway. Миграции в `src/backend/mdm-core/src/main/resources/db/migration/`

4. **Известные проблемы:**
   - Backend endpoint `/visual-structure` временно не используется, frontend генерирует структуру на клиенте
   - Сохранение layout пока не интегрировано с backend

5. **Стиль кода:**
   - Backend: Java с Lombok, Spring Boot conventions
   - Frontend: TypeScript, функциональные компоненты React, Zustand для state

## Полезные ссылки

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health check: `http://localhost:8080/actuator/health`
- Frontend: `http://localhost:3000`

## Следующие шаги

### Для визуального редактора:
См. `docs/TODO_VISUAL_EDITOR.md` для детального плана разработки.

### Что осталось сделать:
См. `docs/REMAINING_WORK.md` для полного списка оставшихся задач по MVP.

### Полная ретроспектива:
См. `docs/RETROSPECTIVE_FULL.md` для детального анализа соответствия RFI требованиям, спринтам и SPARC методологии.

### Общий план:
См. `MVP_PLAN.md` и `docs/DEVELOPMENT_PLAN.md` для общего плана MVP и спринтов.

### Методология:
См. `DEVELOPMENT_PROCESS.md` для детального описания SPARC методологии.
