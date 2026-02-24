# Архитектура MDM системы

## Обзор

MDM система разрабатывается как современное микросервисное решение, поддерживающее развертывание как on-premise, так и SaaS модели.

## Текущая реализация

### Backend (MDM Core Service)

**Технологии:**
- Java 17
- Spring Boot 3.2.0
- PostgreSQL 15+ (основная БД)
- Flyway (миграции БД)
- Maven (сборка)
- JPA/Hibernate (ORM)
- Spring Security (аутентификация и авторизация)
- Jackson (JSON сериализация)

**Структура пакетов:**
```
com.compo.mdm/
├── MdmCoreApplication.java          # Точка входа
├── config/                          # Конфигурации Spring
├── controller/                      # REST контроллеры
│   ├── ModelController             # CRUD для моделей + visual-structure endpoint
│   ├── ModelVisualController        # Визуальный редактор (временно не используется)
│   ├── AttributeTemplateController  # Шаблоны атрибутов
│   ├── RecordController             # CRUD для записей
│   ├── RelationshipController       # Управление связями
│   ├── RelationshipTypeController   # Типы связей
│   └── ...
├── service/                         # Бизнес-логика
│   ├── ModelService                # Управление моделями
│   ├── ModelVisualService           # Визуальный редактор (layout, валидация)
│   ├── AttributeTemplateService     # Шаблоны атрибутов
│   ├── RecordService                # Управление записями
│   ├── RelationshipService          # Управление связями
│   ├── PermissionService            # Проверка прав доступа
│   ├── AuditLogService              # Аудит операций
│   └── ...
├── repository/                      # JPA репозитории
│   ├── ModelRepository
│   ├── ModelLayoutRepository        # Layout для визуального редактора
│   ├── AttributeTemplateRepository  # Шаблоны атрибутов
│   ├── RecordRepository
│   └── ...
├── entity/                          # JPA сущности
│   ├── Model                        # Модель данных
│   ├── Attribute                   # Атрибут модели
│   ├── Record                       # Запись данных
│   ├── ModelLayout                  # Layout модели (позиции узлов)
│   ├── AttributeTemplate            # Шаблон атрибута
│   ├── Relationship                 # Связь между записями
│   ├── RelationshipType             # Тип связи
│   ├── UserRoleAssignment           # Роли пользователей
│   └── ...
├── dto/                             # Data Transfer Objects
│   ├── ModelResponse                # Ответ для модели
│   ├── VisualModelStructureResponse # Структура для визуального редактора
│   ├── SaveLayoutRequest            # Сохранение layout
│   ├── ValidateModelRequest         # Валидация модели
│   ├── AttributeTemplateResponse    # Шаблон атрибута
│   └── ...
├── exception/                       # Обработка исключений
│   ├── GlobalExceptionHandler
│   ├── ResourceNotFoundException
│   └── ValidationException
└── security/                        # Безопасность
    └── SecurityUtils                 # Утилиты для работы с SecurityContext
```

**База данных:**
- PostgreSQL на `localhost:5432`
- База данных: `mdm_db`
- Пользователь: `mdm_user` / `mdm_password`
- Миграции Flyway в `src/main/resources/db/migration/`
- Последняя миграция: `V15__Create_visual_editor_tables.sql` (model_layouts, attribute_templates)

**API Endpoints (основные):**
```
POST   /api/v1/models                      - Создать модель
GET    /api/v1/models                      - Список моделей
GET    /api/v1/models/{id}                 - Получить модель
GET    /api/v1/models/{id}/visual-structure - Визуальная структура для редактора
PUT    /api/v1/models/{id}                 - Обновить модель
DELETE /api/v1/models/{id}                 - Удалить модель

POST   /api/v1/models/{id}/records        - Создать запись
GET    /api/v1/models/{id}/records         - Список записей
GET    /api/v1/models/{id}/records/{id}    - Получить запись
PUT    /api/v1/models/{id}/records/{id}     - Обновить запись
DELETE /api/v1/models/{id}/records/{id}    - Удалить запись

GET    /api/v1/attribute-templates         - Список шаблонов атрибутов
POST   /api/v1/attribute-templates         - Создать шаблон
GET    /api/v1/attribute-templates/{id}    - Получить шаблон
DELETE /api/v1/attribute-templates/{id}    - Удалить шаблон
```

**Порты:**
- Backend: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health check: `http://localhost:8080/actuator/health`

### Frontend (MDM UI)

**Технологии:**
- React 18
- TypeScript 5.x
- Vite (сборка и dev server)
- React Router DOM (навигация)
- Axios (HTTP клиент)
- Zustand (state management для визуального редактора)
- React Flow (граф для визуального редактора)
- @dnd-kit/core (drag-and-drop)

**Структура:**
```
src/
├── main.tsx                          # Точка входа
├── App.tsx                           # Главный компонент + роутинг
├── pages/                            # Страницы приложения
│   ├── ModelsList                    # Список моделей
│   ├── CreateModel                   # Создание модели
│   ├── ModelDetails                  # Детали модели (+ кнопка "Visual Editor")
│   ├── VisualModelEditor             # Визуальный редактор моделей
│   ├── RecordsList                   # Список записей
│   ├── CreateRecord                  # Создание записи
│   ├── DashboardPage                 # Дашборд
│   └── ...
├── components/                       # Переиспользуемые компоненты
│   ├── visual-editor/
│   │   ├── AttributeToolbox         # Панель с типами атрибутов (draggable)
│   │   └── ...
│   └── ...
├── services/                         # API клиенты
│   └── api.ts                        # Axios клиент + все API методы
├── stores/                           # Zustand stores
│   └── visualEditorStore.ts          # Состояние визуального редактора
├── types/                            # TypeScript типы
│   └── index.ts                      # Все типы (Model, Record, VisualModelStructure и т.д.)
└── styles/                           # CSS стили
    ├── App.css                       # Глобальные стили
    └── AttributeToolbox.css          # Стили для панели атрибутов
```

**Порты:**
- Frontend: `http://localhost:3000` (Vite dev server)
- Proxy для `/api` → `http://localhost:8080`

**Роутинг:**
- `/` - Список моделей
- `/models/create` - Создание модели
- `/models/:id` - Детали модели
- `/models/:id/visual-editor` - Визуальный редактор модели
- `/models/:modelId/records` - Список записей модели
- `/dashboard` - Дашборд
- `/login` - Авторизация

## Запуск приложения

### Backend

```powershell
cd src/backend/mdm-core
$env:SPRING_PROFILES_ACTIVE="local"
..\..\..\apache-maven-3.9.12\bin\mvn.cmd spring-boot:run
```

Или с локальным Maven:
```powershell
cd src/backend/mdm-core
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

### Frontend

```powershell
cd src/frontend/mdm-ui
npm run dev
```

Приложение будет доступно на `http://localhost:3000`

## Тестирование

### Backend тесты

```powershell
cd src/backend/mdm-core
mvn test
```

Все тесты находятся в `src/test/java/com/compo/mdm/`:
- `ModelVisualServiceTest` - тесты для визуального редактора
- `AttributeTemplateServiceTest` - тесты для шаблонов атрибутов
- `RelationshipServiceTest` - тесты для связей
- И другие...

### Frontend

```powershell
cd src/frontend/mdm-ui
npm test
```

## Методология разработки

Разработка ведется по методологии **SPARC**:
1. **Specification** - Детальные требования и спецификации
2. **Pseudocode** - Алгоритмическое проектирование
3. **Architecture** - Проектирование архитектуры
4. **Refinement** - TDD циклы разработки (Red-Green-Refactor)
5. **Completion** - Завершение и документация

## Ключевые архитектурные решения

1. **Монолитная структура backend** - пока один сервис MDM Core, в будущем можно разделить на микросервисы
2. **JPA/Hibernate** - для работы с БД, автоматическая генерация схемы через Flyway
3. **REST API** - стандартные REST endpoints с DTO для запросов/ответов
4. **Spring Security** - для аутентификации и авторизации (JWT токены)
5. **Permission-based access control** - проверка прав через `PermissionService`
6. **Audit Logging** - все операции логируются через `AuditLogService`
7. **Vite для frontend** - быстрая сборка и HMR в dev режиме
8. **React Flow для визуального редактора** - библиотека для работы с графами
9. **Zustand для state management** - легковесная альтернатива Redux для визуального редактора

## Агентский слой (видение)

Поверх текущей архитектуры планируется **агентский слой** — AI-агенты, которые работают через те же REST API и подчиняются тем же правам, но добавляют:
- Разговорный интерфейс (NL → API)
- Проактивное управление качеством данных
- Умный импорт и авто-маппинг
- Оркестрацию процессов

Агенты используют ML-сервисы из [AI/ML Roadmap](../AI_ML_ROADMAP.md) как инструменты.

Полное описание: **[docs/VISION_AGENT_LAYER.md](./VISION_AGENT_LAYER.md)**

## Следующие шаги

- См. `docs/TODO_VISUAL_EDITOR.md` для плана разработки визуального редактора.
- См. `docs/VISION_AGENT_LAYER.md` для видения агентского слоя.
