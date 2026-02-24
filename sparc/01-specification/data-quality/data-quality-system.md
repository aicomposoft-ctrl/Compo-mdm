# Спецификация: Data Quality система

**Дата создания:** 2026-02-03  
**Статус:** В разработке  
**Связанные компоненты:** Models, Records, Attributes, AuditLog

---

## 1. Обзор

Система оценки качества данных (Data Quality) предназначена для автоматической оценки и мониторинга качества данных в MDM системе. Система поддерживает настраиваемые метрики качества, автоматический расчет оценок, назначение Data Stewards и управление планами улучшения качества данных.

---

## 2. Контекст и целевая аудитория

### Контекст
- Качество данных критично для принятия решений
- Необходим автоматический мониторинг качества
- Data Stewards должны получать уведомления о проблемах
- Должен работать цикл PDCA (Plan, Do, Check, Act)

### Целевая аудитория
- **Data Stewards:** Отвечают за качество данных в своих доменах
- **Data Owners:** Управляют моделями и следят за общим качеством
- **Администраторы:** Настраивают метрики и правила качества
- **Пользователи:** Видят индикаторы качества при работе с данными

---

## 3. Функциональные требования

### FR-1: Управление метриками качества данных
**Описание:** Система должна поддерживать создание и настройку метрик качества данных.

**Типы метрик:**
- `COMPLETENESS` - полнота данных (обязательные поля заполнены)
- `ACCURACY` - точность данных (соответствие формату, валидность)
- `CONSISTENCY` - консистентность (соответствие бизнес-правилам)
- `TIMELINESS` - своевременность (актуальность данных)
- `UNIQUENESS` - уникальность (отсутствие дубликатов)
- `VALIDITY` - валидность (соответствие типам и ограничениям)

**Входные данные:**
- `modelId` - ID модели данных
- `name` - название метрики
- `type` - тип метрики
- `weight` - вес метрики (0.0 - 1.0)
- `config` - конфигурация метрики (JSON)

**Выходные данные:**
- `DataQualityMetric` объект с ID, настройками

**Валидация:**
- `modelId` должен существовать
- `name` не должен быть пустым (макс. 255 символов)
- `type` должен быть из допустимого списка
- `weight` должен быть в диапазоне 0.0 - 1.0
- Сумма весов всех метрик для модели должна быть <= 1.0

---

### FR-2: Расчет оценок качества данных
**Описание:** Система должна автоматически рассчитывать оценки качества для записей.

**Алгоритм расчета:**
1. Для каждой метрики рассчитывается оценка (0.0 - 1.0)
2. Общая оценка = сумма(метрика.оценка * метрика.вес)
3. Оценка сохраняется в `data_quality_scores`

**Триггеры расчета:**
- При создании/обновлении записи
- По расписанию (ежедневно)
- По запросу пользователя

**Входные данные:**
- `recordId` - ID записи (опционально, если для всех записей модели)
- `modelId` - ID модели

**Выходные данные:**
- `DataQualityScore` объект с общей оценкой и оценками по метрикам

---

### FR-3: Назначение Data Stewards
**Описание:** Система должна поддерживать назначение Data Stewards для моделей данных.

**Входные данные:**
- `userId` - ID пользователя
- `modelId` - ID модели
- `businessUnitId` - ID бизнес-единицы (опционально)

**Выходные данные:**
- `DataSteward` объект

**Валидация:**
- Пользователь должен существовать
- Модель должна существовать
- Пользователь не должен быть уже назначен для этой модели

---

### FR-4: Планы улучшения качества
**Описание:** Система должна поддерживать создание и управление планами улучшения качества данных.

**Входные данные:**
- `modelId` - ID модели
- `name` - название плана
- `description` - описание плана
- `tasks` - список задач

**Выходные данные:**
- `QualityImprovementPlan` объект с задачами

**Валидация:**
- `name` не должен быть пустым
- Должна быть хотя бы одна задача

---

### FR-5: Задачи улучшения качества
**Описание:** Система должна поддерживать создание и отслеживание задач улучшения качества.

**Статусы задач:**
- `PENDING` - ожидает выполнения
- `IN_PROGRESS` - в работе
- `COMPLETED` - завершена
- `CANCELLED` - отменена

**Входные данные:**
- `planId` - ID плана
- `description` - описание задачи
- `assignedTo` - ID назначенного пользователя
- `dueDate` - срок выполнения

**Выходные данные:**
- `QualityImprovementTask` объект

---

### FR-6: Уведомления Data Stewards
**Описание:** Система должна отправлять уведомления Data Stewards о проблемах качества.

**Триггеры:**
- Оценка качества ниже порога (например, < 0.7)
- Обнаружены критические проблемы (дубликаты, невалидные данные)
- Просрочены задачи улучшения качества

**Входные данные:**
- События из системы расчета качества

**Выходные данные:**
- Уведомления через NotificationService

---

### FR-7: Отчеты о качестве данных
**Описание:** Система должна предоставлять отчеты о качестве данных.

**Типы отчетов:**
- Общая оценка качества модели
- Распределение оценок по записям
- Тренды качества во времени
- Топ проблемных записей

**Входные данные:**
- `modelId` - ID модели
- `dateFrom`, `dateTo` - период (опционально)

**Выходные данные:**
- Отчет с метриками и графиками

---

## 4. Нефункциональные требования

### NFR-1: Производительность
- Расчет оценки для одной записи: < 500ms
- Расчет оценок для всех записей модели (1000 записей): < 30 секунд
- Получение отчета: < 2 секунды

### NFR-2: Масштабируемость
- Поддержка до 100 метрик на модель
- Поддержка до 1,000,000 записей на модель
- Асинхронная обработка больших объемов данных

### NFR-3: Надежность
- Расчеты не должны блокировать основные операции
- Ошибки в расчетах не должны влиять на работу системы
- История оценок должна сохраняться

---

## 5. Модель данных

### Таблица: data_quality_metrics

```sql
CREATE TABLE data_quality_metrics (
    id UUID PRIMARY KEY,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL,
    weight DECIMAL(3,2) NOT NULL DEFAULT 0.0,
    config TEXT NOT NULL, -- JSON с конфигурацией метрики
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT data_quality_metrics_model_name_unique UNIQUE (model_id, name),
    CONSTRAINT data_quality_metrics_weight_check CHECK (weight >= 0.0 AND weight <= 1.0)
);
```

**Индексы:**
- `idx_dq_metrics_model` ON data_quality_metrics(model_id)
- `idx_dq_metrics_type` ON data_quality_metrics(type)
- `idx_dq_metrics_active` ON data_quality_metrics(model_id, is_active)

---

### Таблица: data_quality_scores

```sql
CREATE TABLE data_quality_scores (
    id UUID PRIMARY KEY,
    record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    overall_score DECIMAL(5,2) NOT NULL, -- 0.00 - 100.00
    metric_scores TEXT NOT NULL, -- JSON: {metricId: score}
    calculated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT data_quality_scores_record_unique UNIQUE (record_id),
    CONSTRAINT data_quality_scores_overall_check CHECK (overall_score >= 0.0 AND overall_score <= 100.0)
);
```

**Индексы:**
- `idx_dq_scores_record` ON data_quality_scores(record_id)
- `idx_dq_scores_model` ON data_quality_scores(model_id)
- `idx_dq_scores_calculated` ON data_quality_scores(calculated_at DESC)
- `idx_dq_scores_overall` ON data_quality_scores(model_id, overall_score)

---

### Таблица: data_stewards

```sql
CREATE TABLE data_stewards (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    business_unit_id UUID, -- Опционально, для будущей интеграции
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    assigned_by UUID REFERENCES users(id),
    CONSTRAINT data_stewards_user_model_unique UNIQUE (user_id, model_id)
);
```

**Индексы:**
- `idx_data_stewards_user` ON data_stewards(user_id)
- `idx_data_stewards_model` ON data_stewards(model_id)

---

### Таблица: quality_improvement_plans

```sql
CREATE TABLE quality_improvement_plans (
    id UUID PRIMARY KEY,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT', -- DRAFT, ACTIVE, COMPLETED, CANCELLED
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT quality_plans_model_name_unique UNIQUE (model_id, name)
);
```

**Индексы:**
- `idx_quality_plans_model` ON quality_improvement_plans(model_id)
- `idx_quality_plans_status` ON quality_improvement_plans(status)

---

### Таблица: quality_improvement_tasks

```sql
CREATE TABLE quality_improvement_tasks (
    id UUID PRIMARY KEY,
    plan_id UUID NOT NULL REFERENCES quality_improvement_plans(id) ON DELETE CASCADE,
    description TEXT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING', -- PENDING, IN_PROGRESS, COMPLETED, CANCELLED
    assigned_to UUID REFERENCES users(id),
    due_date DATE,
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

**Индексы:**
- `idx_quality_tasks_plan` ON quality_improvement_tasks(plan_id)
- `idx_quality_tasks_assigned` ON quality_improvement_tasks(assigned_to)
- `idx_quality_tasks_status` ON quality_quality_tasks(status)
- `idx_quality_tasks_due_date` ON quality_improvement_tasks(due_date)
```

---

## 6. API Endpoints

### POST /api/v1/data-quality/metrics
**Описание:** Создать метрику качества данных

**Request Body:**
```json
{
  "modelId": "uuid",
  "name": "Completeness Check",
  "type": "COMPLETENESS",
  "weight": 0.3,
  "config": {
    "requiredFields": ["name", "email", "phone"]
  }
}
```

**Response:** 201 Created
```json
{
  "id": "uuid",
  "modelId": "uuid",
  "name": "Completeness Check",
  "type": "COMPLETENESS",
  "weight": 0.3,
  "config": {...},
  "isActive": true,
  "createdAt": "2026-02-03T10:00:00Z"
}
```

---

### GET /api/v1/data-quality/metrics/models/{modelId}
**Описание:** Получить список метрик для модели

**Response:** 200 OK
```json
{
  "content": [
    {
      "id": "uuid",
      "name": "Completeness Check",
      "type": "COMPLETENESS",
      "weight": 0.3,
      "isActive": true
    }
  ]
}
```

---

### POST /api/v1/data-quality/scores/calculate
**Описание:** Рассчитать оценки качества для записи или модели

**Request Body:**
```json
{
  "recordId": "uuid", // опционально
  "modelId": "uuid"
}
```

**Response:** 200 OK
```json
{
  "calculatedCount": 1,
  "message": "Quality scores calculated successfully"
}
```

---

### GET /api/v1/data-quality/scores/records/{recordId}
**Описание:** Получить оценку качества для записи

**Response:** 200 OK
```json
{
  "recordId": "uuid",
  "overallScore": 85.5,
  "metricScores": {
    "metric-id-1": 90.0,
    "metric-id-2": 80.0
  },
  "calculatedAt": "2026-02-03T10:00:00Z"
}
```

---

### GET /api/v1/data-quality/reports/models/{modelId}
**Описание:** Получить отчет о качестве данных модели

**Query Parameters:**
- `dateFrom` - начальная дата (опционально)
- `dateTo` - конечная дата (опционально)

**Response:** 200 OK
```json
{
  "modelId": "uuid",
  "averageScore": 82.5,
  "totalRecords": 1000,
  "recordsByScoreRange": {
    "90-100": 300,
    "80-89": 400,
    "70-79": 200,
    "0-69": 100
  },
  "topIssues": [
    {
      "metricId": "uuid",
      "metricName": "Completeness",
      "affectedRecords": 150,
      "averageScore": 65.0
    }
  ]
}
```

---

### POST /api/v1/data-quality/stewards
**Описание:** Назначить Data Steward для модели

**Request Body:**
```json
{
  "userId": "uuid",
  "modelId": "uuid",
  "businessUnitId": "uuid" // опционально
}
```

**Response:** 201 Created

---

### POST /api/v1/data-quality/improvement-plans
**Описание:** Создать план улучшения качества

**Request Body:**
```json
{
  "modelId": "uuid",
  "name": "Improve Completeness",
  "description": "Plan to improve data completeness",
  "tasks": [
    {
      "description": "Review and fill missing required fields",
      "assignedTo": "uuid",
      "dueDate": "2026-03-01"
    }
  ]
}
```

**Response:** 201 Created

---

## 7. Интеграции

### 7.1 RecordService
- Автоматический расчет оценок при создании/обновлении записей
- Валидация данных согласно метрикам

### 7.2 NotificationService
- Уведомления Data Stewards о проблемах качества
- Уведомления о просроченных задачах

### 7.3 Scheduled Tasks
- Ежедневный пересчет оценок для всех записей
- Проверка просроченных задач

---

## 8. Граничные случаи

### EC-1: Модель удалена
- При удалении модели все метрики, оценки и планы удаляются каскадно

### EC-2: Запись удалена
- Оценка качества удаляется вместе с записью

### EC-3: Нет метрик для модели
- Общая оценка = 0 или не рассчитывается
- Пользователь получает предупреждение

### EC-4: Сумма весов > 1.0
- ValidationException при создании/обновлении метрики

---

## 9. Обработка ошибок

### E-1: Метрика не найдена
- HTTP 404 Not Found
- Сообщение: "Data quality metric not found"

### E-2: Невалидная конфигурация метрики
- HTTP 400 Bad Request
- Сообщение с описанием ошибок валидации

### E-3: Ошибка расчета оценки
- Логирование ошибки
- Возврат частичных результатов или ошибки

---

## 10. Тестовые сценарии

### TS-1: Создание метрики
1. Вызвать API создания метрики
2. Проверить, что метрика создана в БД
3. Проверить валидацию веса

### TS-2: Расчет оценки
1. Создать метрики для модели
2. Создать запись
3. Вызвать расчет оценки
4. Проверить, что оценка рассчитана и сохранена

### TS-3: Назначение Data Steward
1. Назначить пользователя Data Steward для модели
2. Проверить, что назначение сохранено
3. Проверить уникальность (нельзя назначить дважды)

### TS-4: План улучшения
1. Создать план с задачами
2. Проверить, что план и задачи созданы
3. Обновить статус задачи
4. Проверить, что статус обновлен

---

## 11. Будущие улучшения

### UI-1: Визуализация качества данных
- Графики и диаграммы
- Heat maps для визуализации проблемных областей

### UI-2: Автоматические правила улучшения
- Автоматическое исправление простых проблем
- Предложения по улучшению

### UI-3: Интеграция с внешними системами
- Импорт данных качества из внешних источников
- Экспорт отчетов

---

**Версия:** 1.0  
**Дата:** 2026-02-03
