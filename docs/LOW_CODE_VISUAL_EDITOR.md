# Low-Code Визуальный Редактор Моделей

## Описание

Графический low-code интерфейс для создания и редактирования моделей данных через drag-and-drop. Это критическая фича из RFI, которая позволяет пользователям визуально проектировать структуру данных без написания кода.

## Цель

Позволить пользователям:
- Визуально создавать модели данных
- Перетаскивать типы атрибутов из панели инструментов на холст
- Настраивать свойства атрибутов через панель свойств
- Сохранять layout (позиции узлов) для удобной работы
- Использовать шаблоны атрибутов для ускорения работы

## Технологии

### Backend
- **Spring Boot** - основной фреймворк
- **PostgreSQL** - хранение layout данных (таблица `model_layouts`)
- **Jackson ObjectMapper** - сериализация/десериализация JSON полей
- **JPA/Hibernate** - работа с БД

### Frontend
- **React Flow** (`reactflow`) - библиотека для визуализации графов и работы с узлами/ребрами
- **@dnd-kit/core** - drag-and-drop функциональность
- **Zustand** - управление состоянием визуального редактора
- **TypeScript** - типизация

## Архитектура

### Backend компоненты

#### 1. Entity: `ModelLayout`
Хранит позиции модели и атрибутов на холсте:
- `model_id` - ID модели
- `model_position_x/y` - позиция узла модели
- `attribute_positions_json` - JSON с позициями атрибутов `{ "attrId": { "x": 100, "y": 200 } }`
- `created_by`, `created_at`, `updated_at`

#### 2. Entity: `AttributeTemplate`
Переиспользуемые шаблоны атрибутов:
- `name` - название шаблона
- `data_type` - тип данных (STRING, INTEGER, etc.)
- `description` - описание
- `validation_rules` - JSON с правилами валидации
- `unit` - единица измерения (для числовых типов)
- `usage_count` - счетчик использования
- `created_by` - создатель шаблона

#### 3. Service: `ModelVisualService`
Основная логика визуального редактора:

**Методы:**
- `getVisualStructure(UUID modelId, boolean includeRelationships)` - получение визуальной структуры модели
  - Загружает модель из БД
  - Загружает сохраненный layout (если есть)
  - Преобразует модель в `VisualModelNode` с атрибутами
  - Располагает атрибуты по кругу вокруг модели (если нет сохраненных позиций)
  - Возвращает `VisualModelStructureResponse`

- `saveLayout(UUID modelId, SaveLayoutRequest request)` - сохранение layout
  - Сохраняет позицию модели
  - Сохраняет позиции всех атрибутов в JSON формате
  - Создает новый layout или обновляет существующий

- `validateModelStructure(ValidateModelRequest request)` - валидация структуры модели
  - Проверяет название модели (не пустое, длина 2-255 символов)
  - Проверяет наличие хотя бы одного атрибута
  - Проверяет уникальность названий атрибутов
  - Проверяет корректность типов данных
  - Проверяет единицы измерения (только для INTEGER/FLOAT)
  - Возвращает `ValidationResult` с списком ошибок

#### 4. Service: `AttributeTemplateService`
Управление шаблонами атрибутов:

**Методы:**
- `createTemplate(CreateAttributeTemplateRequest)` - создание шаблона
- `getTemplateById(UUID)` - получение шаблона по ID
- `getTemplatesByUser()` - список шаблонов текущего пользователя
- `searchTemplates(String)` - поиск шаблонов по названию/описанию
- `incrementUsage(UUID)` - увеличение счетчика использования
- `deleteTemplate(UUID)` - удаление шаблона

#### 5. Controller: `ModelController`
REST endpoint для визуального редактора:
- `GET /api/v1/models/{id}/visual-structure?includeRelationships=false` - получение структуры

**Примечание:** Изначально был создан отдельный `ModelVisualController`, но для упрощения роутинга endpoint был добавлен в `ModelController`.

### Frontend компоненты

#### 1. Store: `visualEditorStore.ts` (Zustand)
Управление состоянием редактора:

**Состояние:**
- `model: VisualModelNode | null` - текущая модель
- `relatedModels: VisualModelNode[]` - связанные модели
- `nodes: Node[]` - React Flow узлы
- `edges: Edge[]` - React Flow ребра (связи между моделью и атрибутами)
- `selectedNode/Edge` - выбранный элемент
- `mode: 'create' | 'edit'` - режим работы
- `isDirty` - есть несохраненные изменения
- `isSaving` - идет сохранение
- `validationErrors` - ошибки валидации

**Действия:**
- `setModel()` - установка модели и преобразование в React Flow узлы
- `addAttribute()` - добавление нового атрибута (создает узел и ребро)
- `updateAttribute()` - обновление атрибута
- `deleteAttribute()` - удаление атрибута
- `updateNodePosition()` - обновление позиции узла
- `setDirty()` - пометка о наличии изменений

#### 2. Component: `AttributeToolbox`
Панель инструментов с типами атрибутов:

**Функциональность:**
- Отображает категории типов атрибутов:
  - Простые типы: String, Integer, Float, Date, Time, DateTime, Boolean
  - Составные типы: Composite
  - Ссылочные типы: Reference, Reference Array
  - Перечислимые: Enum
- Каждый тип является draggable элементом через `@dnd-kit/core`
- При перетаскивании передает данные: `{ type: 'toolbox', attributeType: 'STRING' }`

#### 3. Component: `VisualModelEditor` (страница)
Главный компонент визуального редактора:

**Функциональность:**
- Загружает модель через `visualEditorApi.getVisualStructure()`
- Отображает `AttributeToolbox` слева
- Отображает `ReactFlow` холст справа
- Обрабатывает drag-and-drop из toolbox на холст
- При drop создает новый атрибут через `addAttribute()` из store
- Обрабатывает изменения узлов (`onNodesChange`) и ребер (`onEdgesChange`)

**Drag-and-Drop логика:**
1. `AttributeToolbox` использует `@dnd-kit/core` для создания draggable элементов
2. `ReactFlow` холст обернут в `DndContext` и `useDroppable`
3. При drop на холст:
   - Извлекается `attributeType` из данных drag
   - Создается новый `VisualAttributeNode` с уникальным ID
   - Позиция вычисляется из координат drop события
   - Вызывается `addAttribute()` из store
   - Store создает React Flow узел и ребро к модели

#### 4. API Client: `visualEditorApi` (в `services/api.ts`)
Методы для работы с визуальным редактором:

**Текущая реализация:**
- `getVisualStructure(id, includeRelationships)` - **клиентская генерация**
  - Загружает модель через `modelsApi.getById(id)`
  - Преобразует `Model` в `VisualModelStructure` на клиенте
  - Располагает атрибуты по кругу вокруг модели
  - **Причина:** Backend endpoint `/visual-structure` был недоступен из-за проблем с роутингом

- `saveLayout(id, layout)` - **заглушка** (пока не реализовано на backend)
- `validateModel(id, model)` - **заглушка** (пока не реализовано на backend)

## Текущее состояние

### ✅ Реализовано

1. **Backend:**
   - ✅ Flyway миграция `V15__Create_visual_editor_tables.sql`
   - ✅ Entity `ModelLayout` и `AttributeTemplate`
   - ✅ Repositories для обеих сущностей
   - ✅ Service `ModelVisualService` с методами `getVisualStructure`, `saveLayout`, `validateModelStructure`
   - ✅ Service `AttributeTemplateService` с CRUD операциями
   - ✅ DTO классы (`VisualModelStructureResponse`, `SaveLayoutRequest`, `ValidateModelRequest`, etc.)
   - ✅ Endpoint `GET /api/v1/models/{id}/visual-structure` в `ModelController`
   - ✅ Unit тесты для обоих сервисов (все проходят)

2. **Frontend:**
   - ✅ Установлены зависимости: `reactflow`, `@dnd-kit/core`, `zustand`
   - ✅ TypeScript типы для визуального редактора
   - ✅ Zustand store `visualEditorStore`
   - ✅ Компонент `AttributeToolbox` с draggable типами атрибутов
   - ✅ Страница `VisualModelEditor` с React Flow холстом
   - ✅ Drag-and-drop логика: перетаскивание из toolbox на холст создает новый атрибут
   - ✅ Навигация: кнопка "🎨 Visual Editor" в `ModelDetails`
   - ✅ Роутинг: `/models/:id/visual-editor`

### 🚧 В процессе / TODO

1. **AttributeLibrary** - компонент для отображения и использования шаблонов атрибутов
2. **PropertiesPanel** - панель свойств для редактирования выбранного атрибута/модели
3. **Сохранение layout** - интеграция `saveLayout` с backend
4. **Серверная валидация** - интеграция `validateModel` с backend
5. **Улучшения UX:**
   - Undo/Redo
   - Удаление атрибутов через контекстное меню
   - Переименование атрибутов
   - Настройка свойств атрибутов (required, unique, unit, validation rules)

## Как использовать

1. Откройте модель в детальном просмотре (`/models/:id`)
2. Нажмите кнопку "🎨 Visual Editor"
3. В левой панели вы увидите типы атрибутов
4. Перетащите тип атрибута (например, "String") на правый холст
5. Отпустите - появится новый узел атрибута, связанный с моделью

## Известные проблемы

1. **Backend endpoint `/visual-structure`** - был недоступен из-за проблем с роутингом, поэтому используется клиентская генерация структуры
2. **Сохранение layout** - пока не интегрировано с backend, изменения не сохраняются
3. **Валидация** - пока только клиентская, серверная валидация не вызывается

## Следующие шаги

См. `docs/TODO_VISUAL_EDITOR.md` для детального плана разработки.
