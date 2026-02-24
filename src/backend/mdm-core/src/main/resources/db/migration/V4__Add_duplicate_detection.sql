-- Duplicate Detection Tables
-- Version: 4.0
-- Description: Add support for duplicate detection and matching

-- Duplicate Groups table
-- Группы потенциальных дубликатов
CREATE TABLE duplicate_groups (
    id UUID PRIMARY KEY ,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING', -- PENDING, REVIEWED, MERGED, REJECTED
    similarity_score FLOAT, -- Средняя схожесть записей в группе
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_by UUID REFERENCES users(id),
    reviewed_at TIMESTAMP,
    CONSTRAINT duplicate_groups_status_check CHECK (status IN ('PENDING', 'REVIEWED', 'MERGED', 'REJECTED'))
);

CREATE INDEX idx_duplicate_groups_model ON duplicate_groups(model_id);
CREATE INDEX idx_duplicate_groups_status ON duplicate_groups(status);
CREATE INDEX idx_duplicate_groups_created_at ON duplicate_groups(created_at DESC);

-- Duplicate Records table
-- Связь записей с группами дубликатов
CREATE TABLE duplicate_records (
    id UUID PRIMARY KEY ,
    duplicate_group_id UUID NOT NULL REFERENCES duplicate_groups(id) ON DELETE CASCADE,
    record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    is_golden BOOLEAN DEFAULT FALSE, -- Является ли запись "золотой" (основной)
    similarity_details VARCHAR(10000), -- Детали схожести с другими записями в группе as JSON
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT duplicate_records_unique UNIQUE (duplicate_group_id, record_id)
);

CREATE INDEX idx_duplicate_records_group ON duplicate_records(duplicate_group_id);
CREATE INDEX idx_duplicate_records_record ON duplicate_records(record_id);
-- Partial index with WHERE is_golden = TRUE is PostgreSQL-specific and not supported in H2.
-- For local H2 profile we use a simple index on is_golden without a WHERE clause.
CREATE INDEX idx_duplicate_records_golden ON duplicate_records(is_golden);

-- Duplicate Matching Rules table
-- Правила сопоставления для определения дубликатов
CREATE TABLE duplicate_matching_rules (
    id UUID PRIMARY KEY ,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    attribute_name VARCHAR(255) NOT NULL,
    weight FLOAT NOT NULL DEFAULT 1.0, -- Весовой коэффициент атрибута (0.0 - 1.0)
    algorithm VARCHAR(50) NOT NULL DEFAULT 'EXACT', -- EXACT, FUZZY, LEVENSHTEIN, JARO_WINKLER
    threshold FLOAT DEFAULT 0.8, -- Порог схожести для этого атрибута (0.0 - 1.0)
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT duplicate_matching_rules_unique UNIQUE (model_id, attribute_name),
    CONSTRAINT duplicate_matching_rules_weight_check CHECK (weight >= 0.0 AND weight <= 1.0),
    CONSTRAINT duplicate_matching_rules_threshold_check CHECK (threshold >= 0.0 AND threshold <= 1.0),
    CONSTRAINT duplicate_matching_rules_algorithm_check CHECK (algorithm IN ('EXACT', 'FUZZY', 'LEVENSHTEIN', 'JARO_WINKLER', 'CONTAINS'))
);

CREATE INDEX idx_duplicate_matching_rules_model ON duplicate_matching_rules(model_id);
-- Partial index with WHERE is_active = TRUE is PostgreSQL-specific and not supported in H2.
-- For local H2 profile we use a simple index on is_active without a WHERE clause.
CREATE INDEX idx_duplicate_matching_rules_active ON duplicate_matching_rules(is_active);

-- Triggers for updated_at (PostgreSQL-style; disabled for H2).
-- In PostgreSQL we would maintain updated_at via BEFORE UPDATE triggers.
-- H2 expects triggers invoking Java code via CALL, so for local profile we
-- rely on application-level updates and keep these triggers commented out.
-- CREATE TRIGGER update_duplicate_groups_updated_at BEFORE UPDATE ON duplicate_groups
--     FOR EACH ROW SET updated_at = CURRENT_TIMESTAMP;
--
-- CREATE TRIGGER update_duplicate_matching_rules_updated_at BEFORE UPDATE ON duplicate_matching_rules
--     FOR EACH ROW SET updated_at = CURRENT_TIMESTAMP;
