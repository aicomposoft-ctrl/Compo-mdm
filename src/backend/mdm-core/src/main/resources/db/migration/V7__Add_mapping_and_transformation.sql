-- Миграция для маппинга и трансформации данных
CREATE TABLE IF NOT EXISTS data_mappings (
    id UUID PRIMARY KEY ,
    data_source_id UUID NOT NULL REFERENCES data_sources(id) ON DELETE CASCADE,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    is_active BOOLEAN DEFAULT TRUE,
    mapping_rules VARCHAR(10000) NOT NULL, -- Правила маппинга полей: [{"sourceField": "name", "targetAttribute": "name", "transformation": {...}}] as JSON
    transformation_rules VARCHAR(10000), -- Общие правила трансформации as JSON
    validation_rules VARCHAR(10000), -- Правила валидации перед маппингом as JSON
    tenant_id UUID,
    created_by UUID,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by UUID,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT data_mappings_name_unique UNIQUE (tenant_id, data_source_id, name)
);

CREATE INDEX idx_data_mappings_data_source ON data_mappings(data_source_id);
CREATE INDEX idx_data_mappings_model ON data_mappings(model_id);
CREATE INDEX idx_data_mappings_tenant_id ON data_mappings(tenant_id);
CREATE INDEX idx_data_mappings_is_active ON data_mappings(is_active);

COMMENT ON TABLE data_mappings IS 'Правила маппинга данных из источников в модели';
COMMENT ON COLUMN data_mappings.mapping_rules IS 'JSON массив правил маппинга: [{"sourceField": "field1", "targetAttribute": "attr1", "transformation": {...}}]';
COMMENT ON COLUMN data_mappings.transformation_rules IS 'Общие правила трансформации данных';
COMMENT ON COLUMN data_mappings.validation_rules IS 'Правила валидации данных перед маппингом';

-- Таблица для истории выполнения маппинга
CREATE TABLE IF NOT EXISTS mapping_executions (
    id UUID PRIMARY KEY ,
    mapping_id UUID NOT NULL REFERENCES data_mappings(id) ON DELETE CASCADE,
    raw_data_record_id UUID REFERENCES raw_data_records(id) ON DELETE SET NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING', -- PENDING, PROCESSING, SUCCESS, ERROR, SKIPPED
    source_data VARCHAR(100000), -- Исходные данные as JSON
    mapped_data VARCHAR(100000), -- Результат маппинга as JSON
    transformed_data VARCHAR(100000), -- Результат трансформации as JSON
    error_message TEXT,
    execution_metadata VARCHAR(10000), -- Метаданные выполнения (время, правила применены, etc.) as JSON
    created_record_id UUID REFERENCES records(id) ON DELETE SET NULL, -- Созданная запись
    tenant_id UUID,
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT mapping_executions_status_check CHECK (status IN ('PENDING', 'PROCESSING', 'SUCCESS', 'ERROR', 'SKIPPED'))
);

CREATE INDEX idx_mapping_executions_mapping ON mapping_executions(mapping_id);
CREATE INDEX idx_mapping_executions_raw_data ON mapping_executions(raw_data_record_id);
CREATE INDEX idx_mapping_executions_status ON mapping_executions(status);
CREATE INDEX idx_mapping_executions_created_record ON mapping_executions(created_record_id);
CREATE INDEX idx_mapping_executions_tenant_id ON mapping_executions(tenant_id);
CREATE INDEX idx_mapping_executions_created_at ON mapping_executions(created_at DESC);

COMMENT ON TABLE mapping_executions IS 'История выполнения маппинга данных';
COMMENT ON COLUMN mapping_executions.source_data IS 'Исходные данные из raw_data';
COMMENT ON COLUMN mapping_executions.mapped_data IS 'Данные после маппинга полей';
COMMENT ON COLUMN mapping_executions.transformed_data IS 'Данные после трансформации';
