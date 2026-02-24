# План разработки Frontend UI для проверки всех use cases из RFI

**Дата:** 2025-01-27  
**Приоритет:** 🔴 КРИТИЧЕСКИЙ  
**Цель:** Реализовать UI для проверки ВСЕХ use cases из RFI через интерфейс

---

## 📋 Требования из RFI_02_User_Interface.md

### 1. Фильтрация данных
- ✅ Базовые фильтры (частично)
- ❌ Сохранение и загрузка пользовательских фильтров (UI)
- ❌ Визуализация активных фильтров
- ❌ Вложенная фильтрация

### 2. Поиск данных
- ✅ Базовый поиск (частично)
- ❌ Логические операторы (AND, OR, NOT)
- ❌ Поиск по частям слов, синонимам
- ❌ Автозаполнение и подсказки
- ❌ История поисковых запросов

### 3. Листинг данных
- ✅ Базовый список (частично)
- ❌ Конфигурируемые столбцы
- ❌ Экспорт (CSV, Excel, PDF)
- ❌ Массовое редактирование
- ❌ Группировка и агрегация

### 4. Визуализация данных
- ✅ Базовый дашборд (частично)
- ❌ Графическое отображение иерархий (дерево)
- ❌ Графические отчеты и диаграммы
- ❌ Настраиваемые дашборды с виджетами

### 5. Интерактивность
- ❌ Персонализация интерфейса (темы)
- ❌ Горячие клавиши
- ❌ Конфигурация виджетов
- ❌ Автосохранение настроек

### 6. Relationships (связи между моделями)
- ❌ **КРИТИЧНО:** UI для создания связей между записями
- ❌ UI для управления типами связей
- ❌ UI для управления правилами моделей
- ❌ Визуализация графа связей
- ❌ Проверка use case "Продукт ↔ Поставщик" (N:M)

---

## 🎯 План реализации (по приоритетам)

### Фаза 1: Relationships UI (КРИТИЧНО) - 1-2 недели

**Цель:** Проверить use case "Продукт ↔ Поставщик" (N:M) через UI

#### 1.1 API клиент для Relationships
- [ ] Добавить `relationshipsApi` в `services/api.ts`
- [ ] Типы для Relationship, RelationshipType, ModelRelationshipRule
- [ ] Методы: createRelationship, getRelationships, getGraph, etc.

#### 1.2 Страница управления типами связей
- [ ] `RelationshipTypesPage.tsx` - список типов связей
- [ ] Создание/редактирование типа связи
- [ ] Выбор cardinality (ONE_TO_ONE, ONE_TO_MANY, MANY_TO_MANY)

#### 1.3 Страница создания связей
- [ ] `CreateRelationshipPage.tsx` или модальное окно
- [ ] Выбор source record
- [ ] Выбор target record
- [ ] Выбор типа связи
- [ ] Выбор direction

#### 1.4 Визуализация графа связей
- [ ] Компонент `RelationshipGraph.tsx` (React Flow)
- [ ] Отображение узлов (записи) и ребер (связи)
- [ ] Интерактивное взаимодействие (клик, hover)
- [ ] Интеграция в `RecordDetails.tsx`

#### 1.5 Управление правилами моделей
- [ ] Страница или модальное окно для правил
- [ ] Создание правила для пары моделей
- [ ] Настройка maxConnections, allowed

**Результат:** Можно проверить use case "Продукт ↔ Поставщик" через UI

---

### Фаза 2: Улучшение фильтрации и поиска - 1-2 недели

#### 2.1 Сохранение фильтров
- [ ] UI для сохранения фильтра
- [ ] Список сохраненных фильтров
- [ ] Быстрое применение сохраненных фильтров
- [ ] Визуализация активных фильтров (чипсы/теги)

#### 2.2 Продвинутый поиск
- [ ] Поле поиска с логическими операторами (AND, OR, NOT)
- [ ] Автозаполнение (debounced search)
- [ ] История поисков (localStorage)
- [ ] Подсказки при вводе

#### 2.3 Вложенная фильтрация
- [ ] UI для добавления нескольких уровней фильтров
- [ ] Группировка фильтров (AND/OR группы)

---

### Фаза 3: Улучшение листинга - 1-2 недели

#### 3.1 Конфигурируемые столбцы
- [ ] Диалог выбора столбцов
- [ ] Сохранение конфигурации (localStorage)
- [ ] Перетаскивание столбцов (drag-and-drop)

#### 3.2 Экспорт данных
- [ ] Кнопка "Экспорт" в списке записей
- [ ] Выбор формата (CSV, Excel, PDF)
- [ ] Экспорт с учетом фильтров

#### 3.3 Массовое редактирование
- [ ] Чекбоксы для выбора записей
- [ ] Панель массовых действий
- [ ] Диалог массового редактирования

#### 3.4 Группировка и агрегация
- [ ] UI для выбора атрибута группировки
- [ ] Отображение агрегатов (сумма, количество, среднее)
- [ ] Разворачивание/сворачивание групп

---

### Фаза 4: Визуализация данных - 1-2 недели

#### 4.1 Графическое отображение иерархий
- [ ] Компонент `HierarchyTree.tsx` (react-d3-tree или react-tree-graph)
- [ ] Отображение дерева иерархий
- [ ] Навигация по уровням
- [ ] Интеграция в `RecordDetails.tsx`

#### 4.2 Графические отчеты
- [ ] Библиотека для графиков (recharts или chart.js)
- [ ] Компоненты: BarChart, LineChart, PieChart
- [ ] Страница создания отчетов
- [ ] Экспорт графиков (PNG, SVG)

#### 4.3 Настраиваемые дашборды
- [ ] Drag-and-drop виджетов
- [ ] Создание/редактирование виджетов
- [ ] Сохранение конфигурации дашборда
- [ ] Разные типы виджетов (графики, таблицы, метрики)

---

### Фаза 5: Персонализация - 1 неделя

#### 5.1 Темы
- [ ] Переключатель темы (светлая/темная)
- [ ] Сохранение в localStorage
- [ ] Применение темы ко всему приложению

#### 5.2 Горячие клавиши
- [ ] Библиотека для горячих клавиш (react-hotkeys-hook)
- [ ] Настройка горячих клавиш
- [ ] Сохранение конфигурации

#### 5.3 Конфигурация виджетов
- [ ] UI для настройки главной страницы
- [ ] Добавление/удаление виджетов
- [ ] Изменение расположения

---

## 🚀 Начинаем с Фазы 1: Relationships UI

**Первая задача:** Добавить API клиент и создать страницу для создания связей

### Шаг 1: API клиент

Добавить в `src/frontend/mdm-ui/src/services/api.ts`:

```typescript
export const relationshipsApi = {
  // Типы связей
  getRelationshipTypes: async (activeOnly?: boolean): Promise<RelationshipType[]>,
  getRelationshipTypeById: async (id: string): Promise<RelationshipType>,
  createRelationshipType: async (request: CreateRelationshipTypeRequest): Promise<RelationshipType>,
  
  // Связи между записями
  createRelationship: async (request: CreateRelationshipRequest): Promise<Relationship>,
  getRelationshipById: async (id: string): Promise<Relationship>,
  deleteRelationship: async (id: string): Promise<void>,
  getRelationshipsByRecord: async (recordId: string): Promise<Relationship[]>,
  getRelationshipGraph: async (recordId: string, maxDepth?: number): Promise<GraphResponse>,
  batchCreateRelationships: async (request: BatchCreateRelationshipRequest): Promise<BatchCreateRelationshipResponse>,
  
  // Правила моделей
  getModelRelationshipRules: async (modelId: string): Promise<ModelRelationshipRule[]>,
  createModelRelationshipRule: async (request: CreateModelRelationshipRuleRequest): Promise<ModelRelationshipRule>,
  deleteModelRelationshipRule: async (id: string): Promise<void>,
};
```

### Шаг 2: Типы

Добавить в `src/frontend/mdm-ui/src/types/index.ts`:

```typescript
export interface RelationshipType {
  id: string;
  name: string;
  description?: string;
  directionType: 'UNIDIRECTIONAL' | 'BIDIRECTIONAL';
  cardinality: 'ONE_TO_ONE' | 'ONE_TO_MANY' | 'MANY_TO_MANY';
  validationRules?: Record<string, any>;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface Relationship {
  id: string;
  sourceRecordId: string;
  targetRecordId: string;
  relationshipType: RelationshipType;
  direction: 'FORWARD' | 'REVERSE' | 'BIDIRECTIONAL';
  metadata?: Record<string, any>;
  createdAt: string;
  updatedAt: string;
}

// ... и другие типы
```

### Шаг 3: Страница создания связей

Создать `src/frontend/mdm-ui/src/pages/CreateRelationship.tsx`:

- Выбор source record (из текущей записи или поиск)
- Выбор target record (поиск по модели)
- Выбор типа связи (список с фильтром по cardinality)
- Выбор direction
- Кнопка "Создать"

### Шаг 4: Интеграция в RecordDetails

Добавить в `RecordDetails.tsx`:
- Вкладка "Связи"
- Список существующих связей
- Кнопка "Создать связь"
- Граф связей (React Flow)

---

## 📊 Приоритеты

### 🔴 Критично (сейчас):
1. Relationships UI (Фаза 1) - для проверки use case "Продукт ↔ Поставщик"
2. API клиент для relationships

### 🟡 Важно (следующие):
3. Улучшение фильтрации и поиска
4. Улучшение листинга
5. Визуализация иерархий

### 🟢 Nice-to-have:
6. Графические отчеты
7. Персонализация

---

## ✅ Критерии успеха

После реализации Фазы 1:
- ✅ Можно создать связь N:M "Продукт ↔ Поставщик" через UI
- ✅ Можно просмотреть граф связей
- ✅ Можно управлять типами связей
- ✅ Можно проверить use case из RFI через интерфейс

---

**Начинаем с Relationships UI прямо сейчас!**
