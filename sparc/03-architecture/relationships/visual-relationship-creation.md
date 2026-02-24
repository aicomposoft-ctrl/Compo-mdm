# Архитектура: Визуальное создание связей между записями

**Версия:** 1.0  
**Дата:** 2026-02-03  
**Статус:** Draft

---

## 1. Обзор архитектуры

Система визуального создания связей состоит из следующих слоев:
- **Database Layer** - таблицы для хранения типов связей, связей между записями и правил моделей
- **Entity Layer** - JPA Entity классы
- **Repository Layer** - JPA Repository интерфейсы
- **Service Layer** - бизнес-логика создания, валидации и управления связями
- **Controller Layer** - REST API endpoints
- **DTO Layer** - Request/Response DTOs
- **Frontend Layer** - React компоненты для визуализации и редактирования

---

## 2. Database Layer

### 2.1 Таблица `relationship_types`

```sql
CREATE TABLE relationship_types (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    description TEXT,
    direction_type VARCHAR(20) NOT NULL CHECK (direction_type IN ('UNIDIRECTIONAL', 'BIDIRECTIONAL')),
    cardinality VARCHAR(20) NOT NULL CHECK (cardinality IN ('ONE_TO_ONE', 'ONE_TO_MANY', 'MANY_TO_MANY')),
    validation_rules TEXT, -- JSON
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_relationship_types_active ON relationship_types(is_active);
CREATE INDEX idx_relationship_types_name ON relationship_types(name);
```

### 2.2 Таблица `relationships`

```sql
CREATE TABLE relationships (
    id UUID PRIMARY KEY,
    source_record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    target_record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    relationship_type_id UUID NOT NULL REFERENCES relationship_types(id) ON DELETE RESTRICT,
    direction VARCHAR(20) NOT NULL CHECK (direction IN ('FORWARD', 'REVERSE', 'BIDIRECTIONAL')),
    metadata TEXT, -- JSON
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP, -- Soft delete
    
    CONSTRAINT relationships_source_target_type_unique UNIQUE (source_record_id, target_record_id, relationship_type_id, deleted_at)
);

CREATE INDEX idx_relationships_source ON relationships(source_record_id, deleted_at);
CREATE INDEX idx_relationships_target ON relationships(target_record_id, deleted_at);
CREATE INDEX idx_relationships_type ON relationships(relationship_type_id);
CREATE INDEX idx_relationships_created ON relationships(created_at);
```

### 2.3 Таблица `model_relationship_rules`

```sql
CREATE TABLE model_relationship_rules (
    id UUID PRIMARY KEY,
    source_model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    target_model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    relationship_type_id UUID NOT NULL REFERENCES relationship_types(id) ON DELETE RESTRICT,
    allowed BOOLEAN NOT NULL DEFAULT TRUE,
    max_connections INTEGER, -- NULL = без ограничений
    validation_rules TEXT, -- JSON
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT model_rules_source_target_type_unique UNIQUE (source_model_id, target_model_id, relationship_type_id)
);

CREATE INDEX idx_model_rules_source_target ON model_relationship_rules(source_model_id, target_model_id);
CREATE INDEX idx_model_rules_type ON model_relationship_rules(relationship_type_id);
```

---

## 3. Entity Layer

### 3.1 Entity: `RelationshipType`

```java
package com.compo.mdm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "relationship_types", uniqueConstraints = {
    @UniqueConstraint(columnNames = "name")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RelationshipType {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 255)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction_type", nullable = false, length = 20)
    private DirectionType directionType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Cardinality cardinality;

    @Column(name = "validation_rules", columnDefinition = "TEXT")
    private String validationRules; // JSON

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public enum DirectionType {
        UNIDIRECTIONAL,
        BIDIRECTIONAL
    }

    public enum Cardinality {
        ONE_TO_ONE,
        ONE_TO_MANY,
        MANY_TO_MANY
    }
}
```

### 3.2 Entity: `Relationship`

```java
package com.compo.mdm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "relationships", uniqueConstraints = {
    @UniqueConstraint(
        columnNames = {"source_record_id", "target_record_id", "relationship_type_id"},
        name = "relationships_source_target_type_unique"
    )
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Relationship {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_record_id", nullable = false)
    private Record sourceRecord;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_record_id", nullable = false)
    private Record targetRecord;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "relationship_type_id", nullable = false)
    private RelationshipType relationshipType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Direction direction;

    @Column(columnDefinition = "TEXT")
    private String metadata; // JSON

    @Column(name = "created_by")
    private UUID createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt; // Soft delete

    public enum Direction {
        FORWARD,
        REVERSE,
        BIDIRECTIONAL
    }
}
```

### 3.3 Entity: `ModelRelationshipRule`

```java
package com.compo.mdm.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "model_relationship_rules", uniqueConstraints = {
    @UniqueConstraint(
        columnNames = {"source_model_id", "target_model_id", "relationship_type_id"},
        name = "model_rules_source_target_type_unique"
    )
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelRelationshipRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_model_id", nullable = false)
    private Model sourceModel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_model_id", nullable = false)
    private Model targetModel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "relationship_type_id", nullable = false)
    private RelationshipType relationshipType;

    @Column(nullable = false)
    @Builder.Default
    private Boolean allowed = true;

    @Column(name = "max_connections")
    private Integer maxConnections; // NULL = без ограничений

    @Column(name = "validation_rules", columnDefinition = "TEXT")
    private String validationRules; // JSON

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
```

---

## 4. Repository Layer

### 4.1 `RelationshipTypeRepository`

```java
package com.compo.mdm.repository;

import com.compo.mdm.entity.RelationshipType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RelationshipTypeRepository extends JpaRepository<RelationshipType, UUID> {
    
    Optional<RelationshipType> findByName(String name);
    
    List<RelationshipType> findByIsActiveTrue();
    
    @Query("SELECT rt FROM RelationshipType rt WHERE rt.isActive = true")
    List<RelationshipType> findAllActive();
}
```

### 4.2 `RelationshipRepository`

```java
package com.compo.mdm.repository;

import com.compo.mdm.entity.Relationship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RelationshipRepository extends JpaRepository<Relationship, UUID> {
    
    @Query("SELECT r FROM Relationship r WHERE r.sourceRecord.id = :sourceRecordId AND r.deletedAt IS NULL")
    List<Relationship> findBySourceRecordId(@Param("sourceRecordId") UUID sourceRecordId);
    
    @Query("SELECT r FROM Relationship r WHERE r.targetRecord.id = :targetRecordId AND r.deletedAt IS NULL")
    List<Relationship> findByTargetRecordId(@Param("targetRecordId") UUID targetRecordId);
    
    @Query("SELECT r FROM Relationship r WHERE r.sourceRecord.id = :sourceRecordId " +
           "AND r.relationshipType.id = :typeId AND r.deletedAt IS NULL")
    List<Relationship> findBySourceAndType(
        @Param("sourceRecordId") UUID sourceRecordId,
        @Param("typeId") UUID typeId
    );
    
    @Query("SELECT r FROM Relationship r WHERE r.sourceRecord.id = :sourceRecordId " +
           "AND r.targetRecord.id = :targetRecordId " +
           "AND r.relationshipType.id = :typeId " +
           "AND r.deletedAt IS NULL")
    Optional<Relationship> findBySourceAndTargetAndType(
        @Param("sourceRecordId") UUID sourceRecordId,
        @Param("targetRecordId") UUID targetRecordId,
        @Param("typeId") UUID typeId
    );
    
    @Query("SELECT COUNT(r) FROM Relationship r WHERE r.sourceRecord.id = :sourceRecordId " +
           "AND r.relationshipType.id = :typeId AND r.deletedAt IS NULL")
    long countBySourceAndType(
        @Param("sourceRecordId") UUID sourceRecordId,
        @Param("typeId") UUID typeId
    );
    
    @Query("SELECT r FROM Relationship r WHERE " +
           "(r.sourceRecord.id = :recordId OR r.targetRecord.id = :recordId) " +
           "AND r.deletedAt IS NULL")
    List<Relationship> findByRecordId(@Param("recordId") UUID recordId);
}
```

### 4.3 `ModelRelationshipRuleRepository`

```java
package com.compo.mdm.repository;

import com.compo.mdm.entity.ModelRelationshipRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ModelRelationshipRuleRepository extends JpaRepository<ModelRelationshipRule, UUID> {
    
    @Query("SELECT r FROM ModelRelationshipRule r WHERE r.sourceModel.id = :sourceModelId " +
           "AND r.targetModel.id = :targetModelId " +
           "AND r.relationshipType.id = :typeId")
    Optional<ModelRelationshipRule> findBySourceAndTargetAndType(
        @Param("sourceModelId") UUID sourceModelId,
        @Param("targetModelId") UUID targetModelId,
        @Param("typeId") UUID typeId
    );
    
    @Query("SELECT r FROM ModelRelationshipRule r WHERE r.sourceModel.id = :modelId")
    List<ModelRelationshipRule> findBySourceModelId(@Param("modelId") UUID modelId);
    
    @Query("SELECT r FROM ModelRelationshipRule r WHERE r.targetModel.id = :modelId")
    List<ModelRelationshipRule> findByTargetModelId(@Param("modelId") UUID modelId);
}
```

---

## 5. Service Layer

### 5.1 `RelationshipTypeService`

**Методы:**
- `createRelationshipType(CreateRelationshipTypeRequest)` - создание типа связи
- `getRelationshipTypeById(UUID)` - получение типа по ID
- `getAllRelationshipTypes()` - список всех типов
- `getActiveRelationshipTypes()` - список активных типов
- `updateRelationshipType(UUID, UpdateRelationshipTypeRequest)` - обновление типа
- `deleteRelationshipType(UUID)` - удаление типа (soft delete)

### 5.2 `RelationshipService`

**Методы:**
- `createRelationship(CreateRelationshipRequest)` - создание связи
- `getRelationshipById(UUID)` - получение связи по ID
- `getRelationshipsByRecordId(UUID)` - все связи для записи
- `getRelationshipGraph(UUID, Integer, UUID, UUID)` - получение графа
- `updateRelationship(UUID, UpdateRelationshipRequest)` - обновление связи
- `deleteRelationship(UUID)` - удаление связи (soft delete)
- `batchCreateRelationships(BatchCreateRelationshipRequest)` - массовое создание
- `hasCycle(UUID, UUID, UUID)` - проверка циклов
- `searchGraph(SearchGraphRequest)` - поиск и фильтрация в графе

### 5.3 `ModelRelationshipRuleService`

**Методы:**
- `createRule(CreateModelRelationshipRuleRequest)` - создание правила
- `getRuleById(UUID)` - получение правила по ID
- `getRulesByModelId(UUID)` - правила для модели
- `updateRule(UUID, UpdateModelRelationshipRuleRequest)` - обновление правила
- `deleteRule(UUID)` - удаление правила
- `validateRelationship(UUID, UUID, UUID)` - валидация возможности связи

---

## 6. Controller Layer

### 6.1 `RelationshipTypeController`

**Endpoints:**
- `GET /api/v1/relationships/types` - список типов
- `GET /api/v1/relationships/types/{id}` - получение типа
- `POST /api/v1/relationships/types` - создание типа
- `PUT /api/v1/relationships/types/{id}` - обновление типа
- `DELETE /api/v1/relationships/types/{id}` - удаление типа

### 6.2 `RelationshipController`

**Endpoints:**
- `POST /api/v1/relationships` - создание связи
- `GET /api/v1/relationships/{id}` - получение связи
- `PUT /api/v1/relationships/{id}` - обновление связи
- `DELETE /api/v1/relationships/{id}` - удаление связи
- `POST /api/v1/relationships/batch` - массовое создание
- `GET /api/v1/relationships/records/{recordId}` - связи для записи
- `GET /api/v1/relationships/graph/{recordId}` - граф для записи
- `GET /api/v1/relationships/graph/model/{modelId}` - граф для модели
- `POST /api/v1/relationships/graph/search` - поиск в графе

### 6.3 `ModelRelationshipRuleController`

**Endpoints:**
- `GET /api/v1/relationships/rules/models/{modelId}` - правила для модели
- `POST /api/v1/relationships/rules` - создание правила
- `PUT /api/v1/relationships/rules/{id}` - обновление правила
- `DELETE /api/v1/relationships/rules/{id}` - удаление правила

---

## 7. DTO Layer

### 7.1 Request DTOs

**CreateRelationshipTypeRequest:**
```java
- name: String
- description: String
- directionType: DirectionType
- cardinality: Cardinality
- validationRules: Map<String, Object>
```

**CreateRelationshipRequest:**
```java
- sourceRecordId: UUID
- targetRecordId: UUID
- relationshipTypeId: UUID
- direction: Direction
- metadata: Map<String, Object>
```

**BatchCreateRelationshipRequest:**
```java
- sourceRecordIds: List<UUID>
- targetRecordId: UUID
- relationshipTypeId: UUID
- direction: Direction
- metadata: Map<String, Object>
```

**CreateModelRelationshipRuleRequest:**
```java
- sourceModelId: UUID
- targetModelId: UUID
- relationshipTypeId: UUID
- allowed: Boolean
- maxConnections: Integer
- validationRules: Map<String, Object>
```

**SearchGraphRequest:**
```java
- recordId: UUID
- searchQuery: String
- relationshipTypeFilter: UUID
- modelFilter: UUID
- dateFrom: LocalDateTime
- dateTo: LocalDateTime
- maxDepth: Integer
```

### 7.2 Response DTOs

**RelationshipTypeResponse:**
```java
- id: UUID
- name: String
- description: String
- directionType: DirectionType
- cardinality: Cardinality
- validationRules: Map<String, Object>
- isActive: Boolean
- createdAt: LocalDateTime
- updatedAt: LocalDateTime
```

**RelationshipResponse:**
```java
- id: UUID
- sourceRecordId: UUID
- sourceRecordName: String
- targetRecordId: UUID
- targetRecordName: String
- relationshipType: RelationshipTypeResponse
- direction: Direction
- metadata: Map<String, Object>
- createdAt: LocalDateTime
- createdBy: UUID
- createdByUsername: String
```

**GraphResponse:**
```java
- nodes: List<NodeResponse>
- edges: List<EdgeResponse>
- centerNodeId: UUID
- filteredNodeCount: Integer
- totalNodeCount: Integer
```

**NodeResponse:**
```java
- id: UUID
- recordId: UUID
- recordName: String
- modelId: UUID
- modelName: String
- level: Integer
```

**EdgeResponse:**
```java
- id: UUID
- sourceId: UUID
- targetId: UUID
- relationshipTypeId: UUID
- relationshipTypeName: String
- direction: Direction
- metadata: Map<String, Object>
```

---

## 8. Frontend Layer

### 8.1 React компоненты

**RelationshipGraphViewer:**
- Отображение графа связей
- Интерактивное взаимодействие (клик, масштабирование)
- Фильтрация и поиск
- Экспорт графа

**RelationshipEditor:**
- Drag-and-drop создание связей
- Выбор записей
- Выбор типа связи
- Валидация в реальном времени

**RelationshipTypeManager:**
- Список типов связей
- Создание/редактирование типов
- Активация/деактивация типов

**ModelRelationshipRuleManager:**
- Управление правилами для моделей
- Создание/редактирование правил
- Просмотр правил

### 8.2 Библиотеки для графов

**Рекомендуемые:**
- **vis.js** - легковесная, хорошая производительность
- **Cytoscape.js** - более функциональная, лучше для больших графов
- **D3.js** - максимальная гибкость, но сложнее в использовании

**Выбор:** vis.js (баланс функциональности и простоты)

---

## 9. Интеграции

### 9.1 Permissions System
- Проверка прав через `@PreAuthorize("hasPermission('RELATIONSHIP', 'CREATE')")`
- Использование `PermissionService.checkPermission()`

### 9.2 AuditLog
- Логирование всех операций
- Типы сущностей: `RELATIONSHIP`, `RELATIONSHIP_TYPE`, `MODEL_RELATIONSHIP_RULE`

### 9.3 Notification System
- Уведомления при создании связей (опционально)
- Уведомления при нарушении правил

### 9.4 Record Service
- Получение данных записей для отображения
- Валидация существования записей

---

## 10. Миграция базы данных

**Файл:** `V14__Create_relationships_system.sql`

**Содержание:**
- Создание таблиц `relationship_types`, `relationships`, `model_relationship_rules`
- Создание индексов
- Вставка предопределенных типов связей:
  - Parent-Child (ONE_TO_MANY, UNIDIRECTIONAL)
  - Reference (ONE_TO_ONE, UNIDIRECTIONAL)
  - Peer-to-Peer (MANY_TO_MANY, BIDIRECTIONAL)
  - Hierarchy (ONE_TO_MANY, UNIDIRECTIONAL)

---

**Следующий шаг:** SPARC Phase 4: Refinement (TDD)
