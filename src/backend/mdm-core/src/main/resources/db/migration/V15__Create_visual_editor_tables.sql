-- Migration: V15__Create_visual_editor_tables.sql
-- Description: Создание таблиц для визуального редактора моделей данных
-- Date: 2026-02-09

-- Таблица layout моделей (сохранение позиций узлов)
CREATE TABLE IF NOT EXISTS model_layouts (
    id UUID PRIMARY KEY,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    model_position_x FLOAT NOT NULL DEFAULT 960,
    model_position_y FLOAT NOT NULL DEFAULT 540,
    attribute_positions TEXT NOT NULL DEFAULT '{}', -- JSON: { "attr-id": { "x": 100, "y": 100 } }
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID REFERENCES users(id),
    
    CONSTRAINT model_layouts_model_unique UNIQUE (model_id)
);

CREATE INDEX IF NOT EXISTS idx_model_layouts_model ON model_layouts(model_id);
CREATE INDEX IF NOT EXISTS idx_model_layouts_created_by ON model_layouts(created_by);

-- Таблица шаблонов атрибутов (библиотека переиспользуемых атрибутов)
CREATE TABLE IF NOT EXISTS attribute_templates (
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

CREATE INDEX IF NOT EXISTS idx_attribute_templates_name ON attribute_templates(name);
CREATE INDEX IF NOT EXISTS idx_attribute_templates_created_by ON attribute_templates(created_by);
CREATE INDEX IF NOT EXISTS idx_attribute_templates_usage ON attribute_templates(usage_count DESC);
CREATE INDEX IF NOT EXISTS idx_attribute_templates_data_type ON attribute_templates(data_type);
