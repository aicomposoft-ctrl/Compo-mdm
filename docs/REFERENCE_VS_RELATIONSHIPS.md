# Разница между Reference атрибутами и Relationship системой

## 🔍 Проблема

В системе есть **два разных механизма** для связей между моделями:

1. **Reference атрибуты** - поле в модели, которое ссылается на другую модель
2. **Relationship система** - отдельная система связей между записями с типами (1:1, 1:N, N:M)

**Проблема:** Reference атрибуты **НЕ указывают** какая связь (1:1 или 1:N), а Relationship система позволяет создавать связи N:M, но **НЕТ UI**.

---

## 1. Reference атрибуты (в модели)

### Что это:
- **Поле в модели**, которое хранит ссылку на запись из другой модели
- Типы: `REFERENCE` (одно значение) или `REFERENCE_ARRAY` (массив значений)

### Где используется:
- В структуре модели (`Attribute.type = REFERENCE` или `REFERENCE_ARRAY`)
- При создании записи - выбираешь одну или несколько записей из связанной модели
- Хранится **внутри данных записи** (в JSON поле `data`)

### Пример:
```json
// Модель "Заказ"
{
  "name": "Заказ #123",
  "customer": "uuid-клиента",  // REFERENCE атрибут
  "products": ["uuid-1", "uuid-2"]  // REFERENCE_ARRAY атрибут
}
```

### Ограничения:
- ❌ **НЕТ указания cardinality** (1:1 или 1:N) на уровне атрибута
- ❌ **НЕ поддерживает N:M** напрямую (только через REFERENCE_ARRAY, но это не полноценная N:M)
- ✅ Простое использование - выбираешь записи при создании/редактировании

### Код:
```java
// Attribute.java
public enum AttributeType {
    REFERENCE,        // Одно значение
    REFERENCE_ARRAY,  // Массив значений
    ...
}

@ManyToOne
private Model referenceModel;  // На какую модель ссылается
```

---

## 2. Relationship система (между записями)

### Что это:
- **Отдельная система связей** между записями
- Связи создаются **между конкретными записями**, а не на уровне модели
- Поддерживает типы: `ONE_TO_ONE`, `ONE_TO_MANY`, `MANY_TO_MANY`

### Где используется:
- Отдельная таблица `relationships` в БД
- Связи создаются через API: `POST /api/v1/relationships`
- Хранится **отдельно от данных записи**

### Пример:
```json
// Связь между записью "Продукт A" и записью "Поставщик X"
{
  "sourceRecordId": "uuid-продукта-A",
  "targetRecordId": "uuid-поставщика-X",
  "relationshipTypeId": "uuid-peer-to-peer",  // MANY_TO_MANY
  "direction": "BIDIRECTIONAL"
}
```

### Преимущества:
- ✅ **Поддерживает N:M** (через тип `MANY_TO_MANY`)
- ✅ **Указывает cardinality** (ONE_TO_ONE, ONE_TO_MANY, MANY_TO_MANY)
- ✅ **Гибкие правила** через `ModelRelationshipRule`
- ✅ **Метаданные** для связи (JSON)

### Код:
```java
// RelationshipType.java
public enum Cardinality {
    ONE_TO_ONE,      // 1:1
    ONE_TO_MANY,     // 1:N
    MANY_TO_MANY     // N:M
}
```

---

## 3. Use Case из RFI: "Продукт" ↔ "Поставщик" (N:M)

**Требование RFI:**
> Пользователь создает связь "многие ко многим" между моделями данных "Продукт" и "Поставщик", позволяя одному продукту иметь нескольких поставщиков, а одному поставщику — поставлять несколько продуктов.

### ❌ Через Reference атрибуты - НЕ РАБОТАЕТ:

**Проблема:**
- Если в модели "Продукт" добавить атрибут `suppliers` типа `REFERENCE_ARRAY` → можно выбрать несколько поставщиков
- НО: в модели "Поставщик" нельзя добавить атрибут `products` типа `REFERENCE_ARRAY` → будет дублирование данных
- НО: нет гарантии, что связь двусторонняя (если добавил поставщика к продукту, не факт что продукт добавится к поставщику)

**Вывод:** Reference атрибуты **НЕ подходят** для N:M связей.

### ✅ Через Relationship систему - РАБОТАЕТ:

**Шаг 1:** Создать тип связи `MANY_TO_MANY`:
```json
POST /api/v1/relationships/types
{
  "name": "Product-Supplier",
  "description": "Связь продукт-поставщик",
  "directionType": "BIDIRECTIONAL",
  "cardinality": "MANY_TO_MANY"
}
```

**Шаг 2:** Создать правило для моделей:
```json
POST /api/v1/models/relationship-rules
{
  "sourceModelId": "uuid-модели-Продукт",
  "targetModelId": "uuid-модели-Поставщик",
  "relationshipTypeId": "uuid-типа-Product-Supplier",
  "allowed": true
}
```

**Шаг 3:** Создать связи между записями:
```json
// Продукт A → Поставщик X
POST /api/v1/relationships
{
  "sourceRecordId": "uuid-продукта-A",
  "targetRecordId": "uuid-поставщика-X",
  "relationshipTypeId": "uuid-типа-Product-Supplier",
  "direction": "BIDIRECTIONAL"
}

// Продукт A → Поставщик Y
POST /api/v1/relationships
{
  "sourceRecordId": "uuid-продукта-A",
  "targetRecordId": "uuid-поставщика-Y",
  "relationshipTypeId": "uuid-типа-Product-Supplier",
  "direction": "BIDIRECTIONAL"
}

// Продукт B → Поставщик X
POST /api/v1/relationships
{
  "sourceRecordId": "uuid-продукта-B",
  "targetRecordId": "uuid-поставщика-X",
  "relationshipTypeId": "uuid-типа-Product-Supplier",
  "direction": "BIDIRECTIONAL"
}
```

**Результат:**
- ✅ Продукт A связан с Поставщиком X и Y
- ✅ Продукт B связан с Поставщиком X
- ✅ Поставщик X связан с Продуктом A и B
- ✅ Поставщик Y связан с Продуктом A

**Вывод:** Relationship система **ПОДХОДИТ** для N:M связей.

---

## 4. Что такое "Peer-to-Peer"?

**Peer-to-Peer** - это предопределенный тип связи в системе Relationships:

```sql
-- Из миграции V14
INSERT INTO relationship_types (..., name, cardinality, ...) VALUES
    (..., 'Peer-to-Peer', 'MANY_TO_MANY', ...);
```

**Характеристики:**
- `cardinality = MANY_TO_MANY` - многие ко многим
- `directionType = BIDIRECTIONAL` - двусторонняя связь
- Используется для равноправных связей между записями

**Пример использования:**
- Продукт ↔ Поставщик (один продукт - много поставщиков, один поставщик - много продуктов)
- Сотрудник ↔ Проект (один сотрудник - много проектов, один проект - много сотрудников)
- Тег ↔ Статья (один тег - много статей, одна статья - много тегов)

---

## 5. Проверка через UI

### ❌ UI для Relationships - НЕТ

**Статус:**
- ✅ Backend API готов (`RelationshipController`, `RelationshipTypeController`)
- ❌ **Frontend UI НЕ реализован**

**Что отсутствует:**
- ❌ Страница управления типами связей
- ❌ Страница управления правилами моделей
- ❌ Визуальный редактор связей (drag-and-drop)
- ❌ Граф связей (интерактивная визуализация)
- ❌ Создание связей между записями через UI

**Источник:** `TESTING_RELATIONSHIPS_API.md`, строки 92-100

### ✅ UI для Reference атрибутов - ЕСТЬ

**Статус:**
- ✅ При создании/редактировании записи есть компоненты:
  - `ReferenceSelect` - для `REFERENCE` типа
  - `ReferenceArraySelect` - для `REFERENCE_ARRAY` типа

**Где используется:**
- `CreateRecord.tsx` - создание записи
- `EditRecord.tsx` - редактирование записи
- `RecordDetails.tsx` - просмотр записи

---

## 6. Как проверить создание связи N:M "Продукт" ↔ "Поставщик"

### Через API (Swagger):

**Шаг 1:** Открой `http://localhost:8080/swagger-ui.html`

**Шаг 2:** Создай тип связи (если еще нет):
```
POST /api/v1/relationships/types
{
  "name": "Product-Supplier",
  "description": "Связь продукт-поставщик (N:M)",
  "directionType": "BIDIRECTIONAL",
  "cardinality": "MANY_TO_MANY"
}
```

**Шаг 3:** Создай правило для моделей:
```
POST /api/v1/models/relationship-rules
{
  "sourceModelId": "uuid-модели-Продукт",
  "targetModelId": "uuid-модели-Поставщик",
  "relationshipTypeId": "uuid-типа-Product-Supplier",
  "allowed": true
}
```

**Шаг 4:** Создай связи между записями:
```
POST /api/v1/relationships
{
  "sourceRecordId": "uuid-продукта",
  "targetRecordId": "uuid-поставщика",
  "relationshipTypeId": "uuid-типа-Product-Supplier",
  "direction": "BIDIRECTIONAL"
}
```

**Шаг 5:** Проверь граф связей:
```
GET /api/v1/relationships/graph/{recordId}?maxDepth=2
```

### Через curl:

```bash
# 1. Получить ID типа связи "Peer-to-Peer" (MANY_TO_MANY)
curl -X GET "http://localhost:8080/api/v1/relationships/types" \
  -H "Authorization: Bearer YOUR_TOKEN"

# 2. Создать связь между продуктом и поставщиком
curl -X POST "http://localhost:8080/api/v1/relationships" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "sourceRecordId": "uuid-продукта",
    "targetRecordId": "uuid-поставщика",
    "relationshipTypeId": "00000000-0000-0000-0000-000000000003",
    "direction": "BIDIRECTIONAL"
  }'
```

---

## 7. Итоговая таблица сравнения

| Характеристика | Reference атрибуты | Relationship система |
|----------------|-------------------|---------------------|
| **Где хранится** | В данных записи (JSON) | Отдельная таблица `relationships` |
| **Уровень** | Уровень модели (атрибут) | Уровень записей (связь между записями) |
| **Cardinality** | ❌ НЕ указывается | ✅ Указывается (ONE_TO_ONE, ONE_TO_MANY, MANY_TO_MANY) |
| **N:M связи** | ❌ НЕ поддерживает | ✅ Поддерживает (MANY_TO_MANY) |
| **UI** | ✅ Есть (ReferenceSelect) | ❌ НЕТ |
| **Использование** | Простые ссылки | Сложные связи с правилами |
| **Пример** | Заказ → Клиент (1:N) | Продукт ↔ Поставщик (N:M) |

---

## 8. Рекомендации

### Для простых связей (1:1, 1:N):
- ✅ Используй **Reference атрибуты**
- Проще в использовании
- Есть UI
- Хранится в данных записи

### Для сложных связей (N:M, с правилами):
- ✅ Используй **Relationship систему**
- Поддерживает N:M
- Гибкие правила
- Метаданные для связи
- ❌ Но нужно создать UI

---

## 9. Что нужно доделать

### Критично:
1. **UI для создания связей** - страница для создания связей между записями
2. **UI для управления типами связей** - страница для создания/редактирования типов
3. **UI для управления правилами моделей** - страница для настройки правил
4. **Визуализация графа связей** - интерактивный граф для просмотра связей
5. **API клиент в frontend** - добавить `relationshipsApi` в `services/api.ts`

### Приоритет: 🔴 Высокий

**Оценка:** 2-3 недели для полного UI

---

## 10. Как проверить через UI (когда будет готово)

### Сценарий: Создать связь N:M "Продукт" ↔ "Поставщик"

**Шаг 1:** Открыть страницу записи "Продукт A"
- URL: `/models/{modelId}/records/{recordId}`
- Должна быть кнопка "Создать связь" или вкладка "Связи"

**Шаг 2:** Нажать "Создать связь"
- Откроется модальное окно или страница создания связи

**Шаг 3:** Выбрать:
- Тип связи: "Product-Supplier" (MANY_TO_MANY)
- Целевая запись: выбрать "Поставщик X" из списка
- Направление: "BIDIRECTIONAL"

**Шаг 4:** Сохранить связь
- Связь создана
- В карточке "Продукт A" отображается список связанных поставщиков
- В карточке "Поставщик X" отображается список связанных продуктов

**Шаг 5:** Проверить граф связей
- На странице записи должна быть вкладка "Граф связей"
- Отображается визуальный граф со всеми связями

---

## 11. Текущий статус проверки

### ✅ Можно проверить через API:
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Endpoints: `/api/v1/relationships/*`
- См. `docs/HOW_TO_VERIFY_RELATIONSHIPS.md`

### ❌ НЕЛЬЗЯ проверить через UI:
- Нет страниц для управления связями
- Нет компонентов для создания связей
- Нет визуализации графа

### ✅ Можно проверить Reference атрибуты через UI:
- При создании/редактировании записи
- Компоненты `ReferenceSelect` и `ReferenceArraySelect` работают

---

**Последнее обновление:** 2025-01-27
