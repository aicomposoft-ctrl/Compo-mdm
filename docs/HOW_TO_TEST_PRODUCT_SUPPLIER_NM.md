# Как проверить связь N:M "Продукт" ↔ "Поставщик"

## ✅ Можно сделать СЕЙЧАС через API

### Шаг 1: Получить ID моделей и записей

**Через Swagger UI** (`http://localhost:8080/swagger-ui.html`):

1. **GET** `/api/v1/models` - найти модели "Продукт" и "Поставщик", записать их ID
2. **GET** `/api/v1/models/{productModelId}/records` - найти записи продуктов, записать ID
3. **GET** `/api/v1/models/{supplierModelId}/records` - найти записи поставщиков, записать ID

### Шаг 2: Получить или создать тип связи MANY_TO_MANY

**Вариант A: Использовать предопределенный тип "Peer-to-Peer"**

```
GET /api/v1/relationships/types
```

Найти тип с `name = "Peer-to-Peer"` и `cardinality = "MANY_TO_MANY"`, записать его ID.

**Вариант B: Создать новый тип связи**

```
POST /api/v1/relationships/types
{
  "name": "Product-Supplier",
  "description": "Связь продукт-поставщик (N:M)",
  "directionType": "BIDIRECTIONAL",
  "cardinality": "MANY_TO_MANY"
}
```

Записать ID созданного типа.

### Шаг 3: Создать правило для моделей

```
POST /api/v1/models/relationship-rules
{
  "sourceModelId": "uuid-модели-Продукт",
  "targetModelId": "uuid-модели-Поставщик",
  "relationshipTypeId": "uuid-типа-связи",
  "allowed": true
}
```

### Шаг 4: Создать связи между записями

**Связь 1: Продукт A → Поставщик X**

```
POST /api/v1/relationships
{
  "sourceRecordId": "uuid-продукта-A",
  "targetRecordId": "uuid-поставщика-X",
  "relationshipTypeId": "uuid-типа-связи",
  "direction": "BIDIRECTIONAL"
}
```

**Связь 2: Продукт A → Поставщик Y**

```
POST /api/v1/relationships
{
  "sourceRecordId": "uuid-продукта-A",
  "targetRecordId": "uuid-поставщика-Y",
  "relationshipTypeId": "uuid-типа-связи",
  "direction": "BIDIRECTIONAL"
}
```

**Связь 3: Продукт B → Поставщик X**

```
POST /api/v1/relationships
{
  "sourceRecordId": "uuid-продукта-B",
  "targetRecordId": "uuid-поставщика-X",
  "relationshipTypeId": "uuid-типа-связи",
  "direction": "BIDIRECTIONAL"
}
```

### Шаг 5: Проверить граф связей

**Для продукта A:**
```
GET /api/v1/relationships/graph/{uuid-продукта-A}?maxDepth=2
```

**Ожидаемый результат:**
- Продукт A связан с Поставщиком X и Y
- Поставщик X связан с Продуктом A и B
- Поставщик Y связан с Продуктом A

---

## ❌ НЕЛЬЗЯ проверить через UI (пока нет)

**Что отсутствует:**
- ❌ Страница для создания связей между записями
- ❌ Страница управления типами связей
- ❌ Визуализация графа связей
- ❌ Компоненты для работы со связями

**Статус:** Backend готов, Frontend UI не реализован

---

## 📝 Что такое "Peer-to-Peer"?

**Peer-to-Peer** - это предопределенный тип связи в системе:

- **ID:** `00000000-0000-0000-0000-000000000003`
- **Название:** "Peer-to-Peer"
- **Cardinality:** `MANY_TO_MANY` (многие ко многим)
- **Direction:** `BIDIRECTIONAL` (двусторонняя)
- **Описание:** "Равноправная связь многие-ко-многим"

**Использование:**
- Для равноправных связей между записями
- Например: Продукт ↔ Поставщик, Сотрудник ↔ Проект, Тег ↔ Статья

---

## 🔍 Разница между Reference и Relationships

**Reference атрибуты:**
- Поле в модели (`Attribute.type = REFERENCE`)
- Хранится в данных записи
- ❌ НЕ указывает cardinality
- ❌ НЕ поддерживает полноценные N:M

**Relationship система:**
- Отдельная таблица `relationships`
- Связи между конкретными записями
- ✅ Указывает cardinality (ONE_TO_ONE, ONE_TO_MANY, MANY_TO_MANY)
- ✅ Поддерживает N:M

**Подробнее:** См. `docs/REFERENCE_VS_RELATIONSHIPS.md`

---

**Последнее обновление:** 2025-01-27
