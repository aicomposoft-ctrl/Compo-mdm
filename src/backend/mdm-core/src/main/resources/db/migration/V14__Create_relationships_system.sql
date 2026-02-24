-- Migration: V14__Create_relationships_system.sql
-- Description: Создание системы визуального создания связей между записями
-- Date: 2026-02-03

-- Таблица типов связей
CREATE TABLE IF NOT EXISTS relationship_types (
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

CREATE INDEX IF NOT EXISTS idx_relationship_types_active ON relationship_types(is_active);
CREATE INDEX IF NOT EXISTS idx_relationship_types_name ON relationship_types(name);

-- Таблица связей между записями
CREATE TABLE IF NOT EXISTS relationships (
    id UUID PRIMARY KEY,
    source_record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    target_record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    relationship_type_id UUID NOT NULL REFERENCES relationship_types(id) ON DELETE RESTRICT,
    direction VARCHAR(20) NOT NULL CHECK (direction IN ('FORWARD', 'REVERSE', 'BIDIRECTIONAL')),
    metadata TEXT, -- JSON
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP -- Soft delete
);

CREATE INDEX IF NOT EXISTS idx_relationships_source ON relationships(source_record_id, deleted_at);
CREATE INDEX IF NOT EXISTS idx_relationships_target ON relationships(target_record_id, deleted_at);
CREATE INDEX IF NOT EXISTS idx_relationships_type ON relationships(relationship_type_id);
CREATE INDEX IF NOT EXISTS idx_relationships_created ON relationships(created_at);

-- Уникальность связи (source, target, type) с учетом soft delete
-- Для H2 используем составной индекс без WHERE (проверка на уровне приложения)
-- Для PostgreSQL можно использовать частичный уникальный индекс с WHERE deleted_at IS NULL
CREATE UNIQUE INDEX IF NOT EXISTS idx_relationships_unique ON relationships(
    source_record_id, target_record_id, relationship_type_id
);

-- Таблица правил связей для моделей
CREATE TABLE IF NOT EXISTS model_relationship_rules (
    id UUID PRIMARY KEY,
    source_model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    target_model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    relationship_type_id UUID NOT NULL REFERENCES relationship_types(id) ON DELETE RESTRICT,
    allowed BOOLEAN NOT NULL DEFAULT TRUE,
    max_connections INTEGER, -- NULL = без ограничений
    validation_rules TEXT, -- JSON
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_model_rules_source_target ON model_relationship_rules(source_model_id, target_model_id);
CREATE INDEX IF NOT EXISTS idx_model_rules_type ON model_relationship_rules(relationship_type_id);

-- Уникальность правила (source_model, target_model, relationship_type)
CREATE UNIQUE INDEX IF NOT EXISTS idx_model_rules_unique ON model_relationship_rules(
    source_model_id, target_model_id, relationship_type_id
);

-- Вставка предопределенных типов связей
-- H2 не поддерживает ON CONFLICT; Flyway выполняет миграцию один раз, поэтому INSERT достаточно
INSERT INTO relationship_types (id, name, description, direction_type, cardinality, is_active) VALUES
    ('00000000-0000-0000-0000-000000000001', 'Parent-Child', 'Иерархическая связь родитель-потомок', 'UNIDIRECTIONAL', 'ONE_TO_MANY', TRUE),
    ('00000000-0000-0000-0000-000000000002', 'Reference', 'Ссылочная связь один-к-одному', 'UNIDIRECTIONAL', 'ONE_TO_ONE', TRUE),
    ('00000000-0000-0000-0000-000000000003', 'Peer-to-Peer', 'Равноправная связь многие-ко-многим', 'BIDIRECTIONAL', 'MANY_TO_MANY', TRUE),
    ('00000000-0000-0000-0000-000000000004', 'Hierarchy', 'Иерархическая связь для древовидных структур', 'UNIDIRECTIONAL', 'ONE_TO_MANY', TRUE);
