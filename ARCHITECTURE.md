# Архитектура MDM системы

## Обзор

MDM система разрабатывается как современное микросервисное решение, поддерживающее развертывание как on-premise, так и SaaS модели.

## Принципы архитектуры

1. **Микросервисная архитектура**: Разделение на независимые сервисы
2. **Cloud-native**: Готовность к K8s и облачным окружениям
3. **Масштабируемость**: Горизонтальное масштабирование
4. **Надежность**: Высокая доступность и отказоустойчивость
5. **Безопасность**: Многоуровневая защита данных
6. **Мультитенантность**: Поддержка SaaS модели

## Высокоуровневая архитектура

```
┌─────────────────────────────────────────────────────────────────┐
│                         Client Layer                            │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐         │
│  │ Web Browser  │  │ Mobile App   │  │  API Clients │         │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘         │
└─────────┼─────────────────┼─────────────────┼──────────────────┘
          │                 │                 │
┌─────────▼─────────────────▼─────────────────▼──────────────────┐
│                      API Gateway Layer                         │
│  ┌──────────────────────────────────────────────────────────┐ │
│  │  Kong / Istio Gateway                                     │ │
│  │  - Authentication                                         │ │
│  │  - Rate Limiting                                          │ │
│  │  - Load Balancing                                         │ │
│  │  - Request Routing                                        │ │
│  └──────────────────────────────────────────────────────────┘ │
└────────────────────────────┬───────────────────────────────────┘
                             │
┌────────────────────────────▼───────────────────────────────────┐
│                    Application Services Layer                   │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐         │
│  │  MDM Core    │  │ Integration  │  │  Analytics   │         │
│  │   Service    │  │   Service    │  │   Service    │         │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘         │
│  ┌──────▼───────┐  ┌──────▼───────┐  ┌──────▼───────┐         │
│  │   Auth       │  │ Notification │  │   Workflow    │         │
│  │   Service    │  │   Service    │  │   Service    │         │
│  └──────────────┘  └──────────────┘  └──────────────┘         │
└────────────────────────────┬───────────────────────────────────┘
                             │
┌────────────────────────────▼───────────────────────────────────┐
│                        Data Layer                                │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐         │
│  │ PostgreSQL   │  │ Elasticsearch│  │    Redis     │         │
│  │ (Master Data)│  │  (Search)    │  │   (Cache)    │         │
│  └──────────────┘  └──────────────┘  └──────────────┘         │
└────────────────────────────┬───────────────────────────────────┘
                             │
┌────────────────────────────▼───────────────────────────────────┐
│                    Event Streaming Layer                         │
│  ┌──────────────────────────────────────────────────────────┐ │
│  │  Apache Kafka                                             │ │
│  │  - Change Events                                          │ │
│  │  - Integration Events                                     │ │
│  │  - Audit Events                                          │ │
│  └──────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────┘
```

## Детальная архитектура сервисов

### 1. MDM Core Service

**Ответственность:**
- Управление моделями данных
- CRUD операции с мастер-данными
- Валидация данных
- Версионирование
- Дедупликация

**Технологии:**
- Spring Boot 3.x
- PostgreSQL (основное хранилище)
- Elasticsearch (поиск)
- Redis (кэш)

**API Endpoints:**
```
POST   /api/v1/models              - Создать модель
GET    /api/v1/models              - Список моделей
GET    /api/v1/models/{id}         - Получить модель
PUT    /api/v1/models/{id}         - Обновить модель
DELETE /api/v1/models/{id}         - Удалить модель

POST   /api/v1/models/{id}/records - Создать запись
GET    /api/v1/models/{id}/records - Список записей
GET    /api/v1/records/{id}         - Получить запись
PUT    /api/v1/records/{id}         - Обновить запись
DELETE /api/v1/records/{id}         - Удалить запись
```

### 2. Integration Service

**Ответственность:**
- ETL процессы
- Интеграция с внешними системами
- Трансформация данных
- Планирование задач

**Технологии:**
- Spring Boot 3.x
- Apache Camel
- Quartz Scheduler
- Kafka Connect

**API Endpoints:**
```
POST   /api/v1/integrations        - Создать интеграцию
GET    /api/v1/integrations        - Список интеграций
POST   /api/v1/integrations/{id}/run - Запустить интеграцию
GET    /api/v1/integrations/{id}/status - Статус интеграции
```

### 3. Analytics Service

**Ответственность:**
- Аналитика данных
- Отчеты
- Дашборды
- Метрики качества данных

**Технологии:**
- Spring Boot 3.x
- ClickHouse (для аналитики)
- Apache Superset или Metabase

### 4. Auth Service

**Ответственность:**
- Аутентификация
- Авторизация
- Управление пользователями
- Управление ролями и правами

**Технологии:**
- Spring Boot 3.x
- Spring Security
- OAuth2 / JWT
- Keycloak (опционально)

### 5. Notification Service

**Ответственность:**
- Уведомления пользователей
- Email уведомления
- Push уведомления
- WebSocket для real-time уведомлений

**Технологии:**
- Spring Boot 3.x
- Spring WebSocket
- RabbitMQ или Kafka

### 6. Workflow Service

**Ответственность:**
- Workflow для согласования
- Управление задачами
- История согласований

**Технологии:**
- Spring Boot 3.x
- Camunda или Activiti

## Модель данных

### Основные сущности

#### Model (Модель данных)
```sql
CREATE TABLE models (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    version INTEGER NOT NULL,
    tenant_id UUID, -- для SaaS
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by UUID,
    updated_by UUID
);
```

#### Attribute (Атрибут модели)
```sql
CREATE TABLE attributes (
    id UUID PRIMARY KEY,
    model_id UUID REFERENCES models(id),
    name VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL, -- string, integer, float, date, time, datetime, boolean, composite, reference, reference_array, enum
    required BOOLEAN DEFAULT FALSE,
    unique BOOLEAN DEFAULT FALSE,
    unit VARCHAR(50), -- единицы измерения для integer/float (kg, m, l, шт, RUB, etc.)
    reference_model_id UUID REFERENCES models(id), -- для reference и reference_array типов
    enum_values JSONB, -- список значений для enum типа ["value1", "value2"]
    composite_schema JSONB, -- схема полей для composite типа
    default_value JSONB, -- значение по умолчанию
    validation_rules JSONB, -- правила валидации (regex, min, max, range, etc.)
    description TEXT,
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    UNIQUE(model_id, name) -- уникальность имени атрибута в рамках модели
);
```

#### Relationship (Связь между моделями)
```sql
CREATE TABLE relationships (
    id UUID PRIMARY KEY,
    source_model_id UUID REFERENCES models(id),
    target_model_id UUID REFERENCES models(id),
    type VARCHAR(20) NOT NULL, -- one_to_one, one_to_many, many_to_many
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP
);
```

#### Record (Запись мастер-данных)
```sql
CREATE TABLE records (
    id UUID PRIMARY KEY,
    model_id UUID REFERENCES models(id),
    tenant_id UUID, -- для SaaS
    data JSONB NOT NULL, -- гибкая структура данных
    version INTEGER NOT NULL,
    status VARCHAR(50), -- draft, approved, archived
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by UUID,
    updated_by UUID
);
```

#### Record Version (Версия записи)
```sql
CREATE TABLE record_versions (
    id UUID PRIMARY KEY,
    record_id UUID REFERENCES records(id),
    version INTEGER NOT NULL,
    data JSONB NOT NULL,
    changed_fields TEXT[],
    created_at TIMESTAMP,
    created_by UUID
);
```

#### Taxonomy (Таксономия)
```sql
CREATE TABLE taxonomies (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    model_id UUID REFERENCES models(id), -- к какой модели применяется таксономия
    tenant_id UUID, -- для SaaS
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    created_by UUID,
    UNIQUE(tenant_id, name) -- уникальность названия таксономии
);
```

#### Taxonomy Category (Категория таксономии)
```sql
CREATE TABLE taxonomy_categories (
    id UUID PRIMARY KEY,
    taxonomy_id UUID REFERENCES taxonomies(id) ON DELETE CASCADE,
    parent_id UUID REFERENCES taxonomy_categories(id), -- для многослойных таксономий
    name VARCHAR(255) NOT NULL,
    description TEXT,
    code VARCHAR(100), -- код категории (опционально)
    level INTEGER, -- уровень в иерархии (0 - корневой)
    path TEXT, -- путь в иерархии (например: "1/2/3")
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    UNIQUE(taxonomy_id, name) -- уникальность имени категории в рамках таксономии
);

CREATE INDEX idx_taxonomy_categories_parent ON taxonomy_categories(parent_id);
CREATE INDEX idx_taxonomy_categories_taxonomy ON taxonomy_categories(taxonomy_id);
```

#### Record Taxonomy Assignment (Привязка записи к категориям)
```sql
CREATE TABLE record_taxonomy_assignments (
    id UUID PRIMARY KEY,
    record_id UUID REFERENCES records(id) ON DELETE CASCADE,
    category_id UUID REFERENCES taxonomy_categories(id) ON DELETE CASCADE,
    created_at TIMESTAMP,
    created_by UUID,
    UNIQUE(record_id, category_id) -- запись может быть только один раз в категории
);

CREATE INDEX idx_record_taxonomy_record ON record_taxonomy_assignments(record_id);
CREATE INDEX idx_record_taxonomy_category ON record_taxonomy_assignments(category_id);
```

#### Record Hierarchy (Иерархия записей)
```sql
CREATE TABLE record_hierarchies (
    id UUID PRIMARY KEY,
    record_id UUID REFERENCES records(id) ON DELETE CASCADE,
    parent_record_id UUID REFERENCES records(id) ON DELETE SET NULL, -- parent в иерархии
    hierarchy_type VARCHAR(50), -- тип иерархии (например: "organizational", "product")
    level INTEGER, -- уровень в иерархии
    path TEXT, -- путь в иерархии (например: "uuid1/uuid2/uuid3")
    created_at TIMESTAMP,
    updated_at TIMESTAMP,
    UNIQUE(record_id, hierarchy_type) -- одна запись может иметь только одного parent в рамках типа иерархии
);

-- Для многослойных иерархий (несколько родителей)
CREATE TABLE record_hierarchy_parents (
    id UUID PRIMARY KEY,
    record_id UUID REFERENCES records(id) ON DELETE CASCADE,
    parent_record_id UUID REFERENCES records(id) ON DELETE CASCADE,
    hierarchy_type VARCHAR(50),
    created_at TIMESTAMP,
    UNIQUE(record_id, parent_record_id, hierarchy_type)
);

CREATE INDEX idx_record_hierarchy_record ON record_hierarchies(record_id);
CREATE INDEX idx_record_hierarchy_parent ON record_hierarchies(parent_record_id);
CREATE INDEX idx_record_hierarchy_parents_record ON record_hierarchy_parents(record_id);
CREATE INDEX idx_record_hierarchy_parents_parent ON record_hierarchy_parents(parent_record_id);
```

## Мультитенантность (SaaS)

### Стратегия: Schema per Tenant

**Преимущества:**
- Хорошая изоляция данных
- Простота бэкапов
- Возможность кастомизации схемы

**Реализация:**
```java
@Configuration
public class TenantDataSourceConfig {
    
    @Bean
    public DataSource dataSource() {
        return new TenantAwareDataSource();
    }
    
    @Bean
    public CurrentTenantIdentifierResolver tenantResolver() {
        return new HeaderTenantIdentifierResolver();
    }
}
```

**Маршрутизация по тенантам:**
- Header: `X-Tenant-ID`
- Subdomain: `tenant1.mdm.example.com`
- Path: `/api/v1/tenants/{tenantId}/...`

## Безопасность

### Аутентификация
- OAuth2 / JWT токены
- Refresh tokens
- Multi-factor authentication (MFA)

### Авторизация
- Role-Based Access Control (RBAC)
- Attribute-Based Access Control (ABAC)
- Row-level security для мультитенантности

### Шифрование
- TLS для передачи данных
- Encryption at rest для БД
- Шифрование чувствительных полей

### Аудит
- Логирование всех операций
- Невозможность удаления логов
- Соответствие GDPR

## Масштабирование

### Горизонтальное масштабирование
- Stateless сервисы
- Shared-nothing архитектура
- Load balancing

### Вертикальное масштабирование
- Оптимизация запросов
- Индексы БД
- Кэширование

### Стратегии кэширования
- Redis для сессий
- Redis для часто запрашиваемых данных
- CDN для статических ресурсов

## Мониторинг и наблюдаемость

### Метрики (Prometheus)
- Request rate
- Error rate
- Latency (p50, p95, p99)
- Throughput
- Resource utilization

### Логирование
- Структурированные логи (JSON)
- Централизованное хранение (ELK/Loki)
- Log levels: DEBUG, INFO, WARN, ERROR

### Трейсинг
- Distributed tracing (Jaeger/Zipkin)
- B3 propagation headers
- Trace correlation

### Алерты
- Critical: System down
- High: High error rate
- Medium: Performance degradation
- Low: Resource warnings

## Развертывание

### On-Premise
```yaml
# Kubernetes deployment
apiVersion: apps/v1
kind: Deployment
metadata:
  name: mdm-core-service
spec:
  replicas: 3
  selector:
    matchLabels:
      app: mdm-core-service
  template:
    metadata:
      labels:
        app: mdm-core-service
    spec:
      containers:
      - name: mdm-core
        image: mdm/core-service:latest
        ports:
        - containerPort: 8080
        env:
        - name: SPRING_PROFILES_ACTIVE
          value: "production"
        resources:
          requests:
            memory: "512Mi"
            cpu: "500m"
          limits:
            memory: "2Gi"
            cpu: "2000m"
        livenessProbe:
          httpGet:
            path: /actuator/health/liveness
            port: 8080
          initialDelaySeconds: 30
          periodSeconds: 10
        readinessProbe:
          httpGet:
            path: /actuator/health/readiness
            port: 8080
          initialDelaySeconds: 10
          periodSeconds: 5
```

### SaaS
- Multi-tenant deployment
- Auto-scaling based on load
- Resource quotas per tenant
- Tenant isolation

## Интеграции

### Внешние системы
- REST API
- SOAP (legacy)
- File-based (CSV, Excel, XML)
- Database connections
- Message queues

### Event-driven интеграции
- Kafka topics для событий
- Webhooks для внешних систем
- Event sourcing для аудита

## Резервное копирование и восстановление

### Стратегия бэкапов
- Ежедневные полные бэкапы
- Почасовые инкрементальные бэкапы
- Хранение бэкапов 30 дней
- Тестирование восстановления еженедельно

### Disaster Recovery
- RTO: 4 часа
- RPO: 1 час
- Geo-replication для критических данных

---

**Версия**: 1.0  
**Дата**: 2025-01-27
