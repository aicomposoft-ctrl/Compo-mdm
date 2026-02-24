# Архитектура: Графический Low-Code Интерфейс для Моделей Данных

**Версия:** 1.0  
**Дата:** 2026-02-09  
**Статус:** Draft

---

## 1. Обзор архитектуры

Система визуального редактора моделей состоит из следующих слоев:

### Frontend Layer
- **React Components** - UI компоненты для визуального редактора
- **State Management** - управление состоянием редактора
- **Graph Visualization** - библиотека для отображения графа
- **Drag-and-Drop** - библиотека для перетаскивания элементов

### Backend Layer
- **Controller Layer** - REST API endpoints для визуализации
- **Service Layer** - бизнес-логика валидации и сохранения
- **Repository Layer** - доступ к данным
- **Database Layer** - таблицы для хранения layout и шаблонов

---

## 2. Выбор технологий

### 2.1 Графическая библиотека

**Выбор: React Flow**

**Обоснование:**
- ✅ Специально разработана для React
- ✅ Поддержка drag-and-drop из коробки
- ✅ Хорошая производительность (виртуализация)
- ✅ Активная поддержка и документация
- ✅ Поддержка кастомных узлов и ребер
- ✅ Встроенная поддержка zoom и pan
- ✅ TypeScript поддержка

**Альтернативы:**
- **D3.js** - более гибкая, но сложнее в интеграции с React
- **Cytoscape.js** - хорошая для больших графов, но избыточна для нашей задачи

**Установка:**
```bash
npm install reactflow
```

### 2.2 Drag-and-Drop

**Выбор: @dnd-kit**

**Обоснование:**
- ✅ Современная библиотека для React
- ✅ Хорошая производительность
- ✅ Поддержка touch устройств
- ✅ Гибкая настройка
- ✅ TypeScript поддержка

**Альтернативы:**
- **react-dnd** - популярная, но более старая
- **react-beautiful-dnd** - не поддерживает свободное позиционирование

**Установка:**
```bash
npm install @dnd-kit/core @dnd-kit/sortable @dnd-kit/utilities
```

### 2.3 State Management

**Выбор: Zustand**

**Обоснование:**
- ✅ Легковесная библиотека
- ✅ Простой API
- ✅ TypeScript поддержка
- ✅ Хорошая производительность
- ✅ Не требует провайдеров

**Альтернативы:**
- **Redux Toolkit** - избыточен для нашей задачи
- **Context API** - может быть медленным при частых обновлениях

**Установка:**
```bash
npm install zustand
```

### 2.4 Форма валидации

**Выбор: React Hook Form**

**Обоснование:**
- ✅ Уже используется в проекте (предположительно)
- ✅ Хорошая производительность
- ✅ Простая валидация
- ✅ TypeScript поддержка

**Установка:**
```bash
npm install react-hook-form
```

---

## 3. Frontend Architecture

### 3.1 Структура компонентов

```
src/frontend/mdm-ui/src/
├── pages/
│   └── VisualModelEditor.tsx          # Главная страница редактора
├── components/
│   ├── visual-editor/
│   │   ├── ModelCanvas.tsx            # Canvas с графом (React Flow)
│   │   ├── ModelNode.tsx               # Узел модели
│   │   ├── AttributeNode.tsx           # Узел атрибута
│   │   ├── RelationshipEdge.tsx        # Ребро связи
│   │   ├── AttributeToolbox.tsx        # Панель инструментов
│   │   ├── AttributeLibrary.tsx        # Библиотека атрибутов
│   │   ├── PropertiesPanel.tsx        # Панель свойств
│   │   ├── ValidationPanel.tsx        # Панель валидации
│   │   └── LayoutControls.tsx         # Управление layout
│   └── forms/
│       └── AttributeForm.tsx           # Форма редактирования атрибута (существующая)
├── stores/
│   └── visualEditorStore.ts           # Zustand store для состояния редактора
├── hooks/
│   ├── useVisualModel.ts              # Хук для загрузки модели
│   ├── useAttributeLibrary.ts        # Хук для работы с библиотекой
│   └── useModelValidation.ts         # Хук для валидации
├── services/
│   └── visualEditorApi.ts             # API клиент для визуального редактора
└── types/
    └── visualEditor.ts                # TypeScript типы для редактора
```

### 3.2 Компонент: VisualModelEditor

**Ответственность:**
- Главный контейнер редактора
- Управление маршрутизацией (создание/редактирование)
- Координация всех подкомпонентов

**Props:**
```typescript
interface VisualModelEditorProps {
  modelId?: string; // undefined для создания новой модели
  mode: 'create' | 'edit';
}
```

**Структура:**
```tsx
<VisualModelEditor>
  <Header>
    <SaveButton />
    <CancelButton />
    <ExportButton />
    <ImportButton />
  </Header>
  <MainContent>
    <AttributeToolbox />
    <ModelCanvas />
    <AttributeLibrary />
  </MainContent>
  <Sidebar>
    <PropertiesPanel />
    <ValidationPanel />
  </Sidebar>
</VisualModelEditor>
```

### 3.3 Компонент: ModelCanvas

**Ответственность:**
- Отображение графа модели
- Обработка взаимодействий (клик, drag, zoom, pan)
- Управление позициями узлов

**Технология:** React Flow

**Структура:**
```tsx
<ReactFlow
  nodes={nodes}
  edges={edges}
  onNodesChange={handleNodesChange}
  onEdgesChange={handleEdgesChange}
  onNodeClick={handleNodeClick}
  onDrop={handleDrop}
  onDragOver={handleDragOver}
  fitView
  minZoom={0.1}
  maxZoom={2}
>
  <Background />
  <Controls />
  <MiniMap />
</ReactFlow>
```

### 3.4 Компонент: AttributeToolbox

**Ответственность:**
- Отображение доступных типов атрибутов
- Drag-and-drop источники для типов атрибутов

**Структура:**
```tsx
<AttributeToolbox>
  <ToolboxSection title="Простые типы">
    <DraggableAttributeType type="STRING" icon="text" />
    <DraggableAttributeType type="INTEGER" icon="number" />
    <DraggableAttributeType type="FLOAT" icon="decimal" />
    <DraggableAttributeType type="DATE" icon="calendar" />
    <DraggableAttributeType type="TIME" icon="clock" />
    <DraggableAttributeType type="DATETIME" icon="datetime" />
    <DraggableAttributeType type="BOOLEAN" icon="checkbox" />
  </ToolboxSection>
  <ToolboxSection title="Составные типы">
    <DraggableAttributeType type="COMPOSITE" icon="folder" />
  </ToolboxSection>
  <ToolboxSection title="Ссылочные типы">
    <DraggableAttributeType type="REFERENCE" icon="link" />
    <DraggableAttributeType type="REFERENCE_ARRAY" icon="links" />
  </ToolboxSection>
  <ToolboxSection title="Перечислимые">
    <DraggableAttributeType type="ENUM" icon="list" />
  </ToolboxSection>
</AttributeToolbox>
```

### 3.5 Компонент: AttributeLibrary

**Ответственность:**
- Отображение библиотеки переиспользуемых атрибутов
- Поиск по библиотеке
- Drag-and-drop источники для шаблонов

**Структура:**
```tsx
<AttributeLibrary>
  <SearchBox onSearch={handleSearch} />
  <LibraryList>
    {templates.map(template => (
      <DraggableTemplate
        key={template.id}
        template={template}
        onDragStart={handleDragStart}
      />
    ))}
  </LibraryList>
  <SaveToLibraryButton attribute={selectedAttribute} />
</AttributeLibrary>
```

### 3.6 Компонент: PropertiesPanel

**Ответственность:**
- Отображение свойств выбранного узла
- Редактирование свойств
- Удаление узла

**Структура:**
```tsx
<PropertiesPanel>
  {selectedNode && (
    <>
      <NodeHeader>
        <NodeIcon type={selectedNode.type} />
        <NodeTitle>{selectedNode.name}</NodeTitle>
      </NodeHeader>
      <NodeForm
        node={selectedNode}
        onChange={handleNodeChange}
        onSave={handleSave}
        onDelete={handleDelete}
      />
    </>
  )}
</PropertiesPanel>
```

### 3.7 State Management: Zustand Store

**Файл:** `stores/visualEditorStore.ts`

**Состояние:**
```typescript
interface VisualEditorState {
  // Модель
  model: VisualModelNode | null;
  relatedModels: VisualModelNode[];
  
  // Узлы и ребра
  nodes: Node[];
  edges: Edge[];
  
  // Выбранные элементы
  selectedNode: VisualNode | null;
  selectedEdge: VisualEdge | null;
  
  // Режимы
  mode: 'create' | 'edit';
  isDirty: boolean;
  isSaving: boolean;
  
  // Валидация
  validationErrors: ValidationError[];
  
  // Layout
  layoutType: 'circular' | 'hierarchical' | 'force-directed';
  
  // Действия
  setModel: (model: VisualModelNode) => void;
  addAttribute: (attribute: VisualAttributeNode) => void;
  updateAttribute: (id: string, updates: Partial<VisualAttributeNode>) => void;
  deleteAttribute: (id: string) => void;
  selectNode: (node: VisualNode | null) => void;
  updateNodePosition: (id: string, position: Position) => void;
  validate: () => ValidationResult;
  save: () => Promise<Model>;
  reset: () => void;
}
```

**Реализация:**
```typescript
import { create } from 'zustand';

export const useVisualEditorStore = create<VisualEditorState>((set, get) => ({
  model: null,
  relatedModels: [],
  nodes: [],
  edges: [],
  selectedNode: null,
  selectedEdge: null,
  mode: 'create',
  isDirty: false,
  isSaving: false,
  validationErrors: [],
  layoutType: 'circular',
  
  setModel: (model) => {
    // Преобразовать модель в узлы и ребра
    const nodes = convertModelToNodes(model);
    const edges = convertModelToEdges(model);
    set({ model, nodes, edges, isDirty: false });
  },
  
  addAttribute: (attribute) => {
    const nodes = [...get().nodes, convertAttributeToNode(attribute)];
    set({ nodes, isDirty: true });
  },
  
  // ... другие действия
}));
```

---

## 4. Backend Architecture

### 4.1 Новые API Endpoints

#### 4.1.1 Получение структуры модели для визуализации

```
GET /api/v1/models/{id}/visual-structure
```

**Controller:** `ModelVisualController`

**Service:** `ModelVisualService`

**Response:**
```json
{
  "model": {
    "id": "uuid",
    "name": "Product",
    "description": "...",
    "attributes": [
      {
        "id": "uuid",
        "name": "name",
        "dataType": "STRING",
        "required": true,
        "position": { "x": 100, "y": 100 }
      }
    ]
  },
  "relatedModels": [
    {
      "id": "uuid",
      "name": "Supplier",
      "attributes": [...]
    }
  ],
  "relationships": [
    {
      "id": "uuid",
      "sourceModelId": "uuid",
      "targetModelId": "uuid",
      "type": "ONE_TO_MANY"
    }
  ],
  "layout": {
    "modelPosition": { "x": 960, "y": 540 },
    "attributePositions": {
      "attr-id-1": { "x": 100, "y": 100 }
    }
  }
}
```

#### 4.1.2 Сохранение layout модели

```
POST /api/v1/models/{id}/layout
```

**Request:**
```json
{
  "modelPosition": { "x": 960, "y": 540 },
  "attributePositions": {
    "attr-id-1": { "x": 100, "y": 100 },
    "attr-id-2": { "x": 200, "y": 200 }
  }
}
```

#### 4.1.3 Валидация структуры модели

```
POST /api/v1/models/validate
```

**Request:**
```json
{
  "name": "Product",
  "attributes": [
    {
      "name": "name",
      "dataType": "STRING",
      "required": true
    }
  ]
}
```

**Response:**
```json
{
  "valid": true,
  "errors": [
    {
      "field": "attributes[0].name",
      "message": "Attribute name is required"
    }
  ]
}
```

### 4.2 Библиотека атрибутов API

#### 4.2.1 Получение шаблонов

```
GET /api/v1/attribute-templates
GET /api/v1/attribute-templates?search=name
```

#### 4.2.2 Создание шаблона

```
POST /api/v1/attribute-templates
```

**Request:**
```json
{
  "name": "Product Name",
  "dataType": "STRING",
  "description": "Standard product name attribute",
  "validationRules": {
    "maxLength": 255
  }
}
```

#### 4.2.3 Удаление шаблона

```
DELETE /api/v1/attribute-templates/{id}
```

### 4.3 Database Schema

#### 4.3.1 Таблица `model_layouts`

```sql
CREATE TABLE model_layouts (
    id UUID PRIMARY KEY,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    model_position_x FLOAT NOT NULL,
    model_position_y FLOAT NOT NULL,
    attribute_positions TEXT NOT NULL, -- JSON: { "attr-id": { "x": 100, "y": 100 } }
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id),
    
    CONSTRAINT model_layouts_model_unique UNIQUE (model_id)
);

CREATE INDEX idx_model_layouts_model ON model_layouts(model_id);
```

#### 4.3.2 Таблица `attribute_templates`

```sql
CREATE TABLE attribute_templates (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    data_type VARCHAR(50) NOT NULL,
    description TEXT,
    validation_rules TEXT, -- JSON
    unit VARCHAR(50),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usage_count INTEGER NOT NULL DEFAULT 0,
    
    CONSTRAINT attribute_templates_name_user_unique UNIQUE (name, created_by)
);

CREATE INDEX idx_attribute_templates_name ON attribute_templates(name);
CREATE INDEX idx_attribute_templates_created_by ON attribute_templates(created_by);
CREATE INDEX idx_attribute_templates_usage ON attribute_templates(usage_count DESC);
```

### 4.4 Entity Classes

#### 4.4.1 ModelLayout

```java
@Entity
@Table(name = "model_layouts")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelLayout {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @OneToOne
    @JoinColumn(name = "model_id", nullable = false, unique = true)
    private Model model;
    
    @Column(name = "model_position_x", nullable = false)
    private Float modelPositionX;
    
    @Column(name = "model_position_y", nullable = false)
    private Float modelPositionY;
    
    @Column(name = "attribute_positions", columnDefinition = "TEXT", nullable = false)
    private String attributePositionsJson; // JSON
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    
    @Column(name = "created_by")
    private UUID createdBy;
}
```

#### 4.4.2 AttributeTemplate

```java
@Entity
@Table(name = "attribute_templates")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttributeTemplate {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @Column(nullable = false, length = 255)
    private String name;
    
    @Column(name = "data_type", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private AttributeType dataType;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Column(name = "validation_rules", columnDefinition = "TEXT")
    private String validationRulesJson; // JSON
    
    @Column(length = 50)
    private String unit;
    
    @Column(name = "created_by", nullable = false)
    private UUID createdBy;
    
    @Column(name = "usage_count", nullable = false)
    @Builder.Default
    private Integer usageCount = 0;
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
```

### 4.5 Service Classes

#### 4.5.1 ModelVisualService

```java
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ModelVisualService {
    private final ModelRepository modelRepository;
    private final ModelLayoutRepository modelLayoutRepository;
    private final RelationshipService relationshipService;
    private final ObjectMapper objectMapper;
    
    public VisualModelStructureResponse getVisualStructure(UUID modelId, boolean includeRelationships) {
        // Реализация из псевдокода
    }
    
    public void saveLayout(UUID modelId, SaveLayoutRequest request, UUID userId) {
        // Сохранение layout
    }
    
    public ValidationResult validateModelStructure(ValidateModelRequest request) {
        // Валидация структуры
    }
}
```

#### 4.5.2 AttributeTemplateService

```java
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AttributeTemplateService {
    private final AttributeTemplateRepository templateRepository;
    private final AuditLogService auditLogService;
    
    public AttributeTemplateResponse createTemplate(CreateAttributeTemplateRequest request, UUID userId) {
        // Создание шаблона
    }
    
    public List<AttributeTemplateResponse> getTemplates(String searchQuery) {
        // Получение шаблонов
    }
    
    public void deleteTemplate(UUID templateId, UUID userId) {
        // Удаление шаблона
    }
    
    public void incrementUsage(UUID templateId) {
        // Увеличение счетчика использования
    }
}
```

### 4.6 Controller Classes

#### 4.6.1 ModelVisualController

```java
@RestController
@RequestMapping("/api/v1/models")
@RequiredArgsConstructor
public class ModelVisualController {
    private final ModelVisualService modelVisualService;
    
    @GetMapping("/{id}/visual-structure")
    public ResponseEntity<VisualModelStructureResponse> getVisualStructure(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "false") boolean includeRelationships) {
        // Реализация
    }
    
    @PostMapping("/{id}/layout")
    public ResponseEntity<Void> saveLayout(
            @PathVariable UUID id,
            @RequestBody SaveLayoutRequest request) {
        // Реализация
    }
    
    @PostMapping("/validate")
    public ResponseEntity<ValidationResult> validateModel(
            @RequestBody ValidateModelRequest request) {
        // Реализация
    }
}
```

#### 4.6.2 AttributeTemplateController

```java
@RestController
@RequestMapping("/api/v1/attribute-templates")
@RequiredArgsConstructor
public class AttributeTemplateController {
    private final AttributeTemplateService templateService;
    
    @GetMapping
    public ResponseEntity<List<AttributeTemplateResponse>> getTemplates(
            @RequestParam(required = false) String search) {
        // Реализация
    }
    
    @PostMapping
    public ResponseEntity<AttributeTemplateResponse> createTemplate(
            @RequestBody CreateAttributeTemplateRequest request) {
        // Реализация
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTemplate(@PathVariable UUID id) {
        // Реализация
    }
}
```

---

## 5. Интеграция с существующими системами

### 5.1 ModelService

**Использование:**
- `ModelService.createModel()` - для создания модели
- `ModelService.updateModel()` - для обновления модели
- `ModelService.getModelById()` - для загрузки модели

**Изменения:** Не требуются

### 5.2 RelationshipService

**Использование:**
- `RelationshipService.createRelationship()` - для создания связи между моделями
- `RelationshipService.getRelationshipGraph()` - для получения графа связей

**Изменения:** Не требуются

### 5.3 PermissionService

**Использование:**
- Проверка прав на редактирование модели
- Проверка прав на создание шаблонов

**Изменения:** Не требуются

### 5.4 AuditLogService

**Использование:**
- Логирование действий в визуальном редакторе
- Логирование создания/удаления шаблонов

**Изменения:** Не требуются

---

## 6. Производительность и оптимизация

### 6.1 Frontend оптимизации

1. **Виртуализация узлов**
   - Использовать `react-window` для больших списков атрибутов
   - Ленивая загрузка связанных моделей

2. **Мемоизация**
   - `React.memo` для компонентов узлов
   - `useMemo` для вычисляемых значений
   - `useCallback` для обработчиков событий

3. **Debouncing**
   - Debounce для сохранения позиций узлов
   - Debounce для поиска в библиотеке

### 6.2 Backend оптимизации

1. **Кэширование**
   - Кэширование структуры модели (Redis)
   - Кэширование шаблонов атрибутов

2. **Batch операции**
   - Batch сохранение позиций атрибутов
   - Batch валидация

3. **Индексы**
   - Индексы на `model_layouts.model_id`
   - Индексы на `attribute_templates.name` и `created_by`

---

## 7. Безопасность

### 7.1 Авторизация

- Проверка прав на редактирование модели (`PermissionService.checkPermission`)
- Проверка прав на создание шаблонов (только для авторизованных пользователей)
- Проверка прав на удаление шаблонов (только создатель или администратор)

### 7.2 Валидация

- Валидация всех входных данных на backend
- Санитизация названий и описаний
- Ограничение размера JSON структур

---

## 8. Тестирование

### 8.1 Frontend тесты

- Unit тесты для компонентов (Jest + React Testing Library)
- Integration тесты для взаимодействий
- E2E тесты для основных сценариев (Playwright)

### 8.2 Backend тесты

- Unit тесты для сервисов (JUnit)
- Integration тесты для контроллеров (MockMvc)
- Тесты валидации

---

## 9. Миграция данных

### 9.1 Миграция V15: Model Layouts и Attribute Templates

```sql
-- Таблица model_layouts
CREATE TABLE model_layouts (
    id UUID PRIMARY KEY,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    model_position_x FLOAT NOT NULL DEFAULT 960,
    model_position_y FLOAT NOT NULL DEFAULT 540,
    attribute_positions TEXT NOT NULL DEFAULT '{}',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id),
    CONSTRAINT model_layouts_model_unique UNIQUE (model_id)
);

CREATE INDEX idx_model_layouts_model ON model_layouts(model_id);

-- Таблица attribute_templates
CREATE TABLE attribute_templates (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    data_type VARCHAR(50) NOT NULL,
    description TEXT,
    validation_rules TEXT,
    unit VARCHAR(50),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usage_count INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT attribute_templates_name_user_unique UNIQUE (name, created_by)
);

CREATE INDEX idx_attribute_templates_name ON attribute_templates(name);
CREATE INDEX idx_attribute_templates_created_by ON attribute_templates(created_by);
CREATE INDEX idx_attribute_templates_usage ON attribute_templates(usage_count DESC);
```

---

## 10. Развертывание

### 10.1 Зависимости

**Frontend:**
```json
{
  "dependencies": {
    "reactflow": "^11.10.0",
    "@dnd-kit/core": "^6.0.8",
    "@dnd-kit/sortable": "^7.0.2",
    "@dnd-kit/utilities": "^3.2.1",
    "zustand": "^4.4.7"
  }
}
```

**Backend:**
- Нет новых зависимостей (используются существующие)

### 10.2 Конфигурация

**Frontend:**
- Настройка React Flow провайдера
- Настройка DnD провайдера

**Backend:**
- Настройка CORS для новых endpoints
- Настройка rate limiting

---

## 11. Документация

### 11.1 API документация

- Swagger/OpenAPI для новых endpoints
- Примеры запросов и ответов

### 11.2 Пользовательская документация

- Руководство пользователя визуального редактора
- Видео-туториал
- FAQ

---

**Статус:** ✅ Архитектура завершена  
**Следующий шаг:** SPARC Phase 4: Refinement (TDD) - разработка
