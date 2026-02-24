-- Миграция для правил очистки данных
CREATE TABLE IF NOT EXISTS data_cleansing_rules (
    id UUID PRIMARY KEY ,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    rule_type VARCHAR(50) NOT NULL, -- VALIDATION, NORMALIZATION, DEDUPLICATION, FILTERING
    applies_to VARCHAR(50) NOT NULL DEFAULT 'ALL', -- ALL, RAW_DATA, MAPPED_DATA, TRANSFORMED_DATA
    rule_config VARCHAR(10000) NOT NULL, -- Конфигурация правила as JSON
    is_active BOOLEAN DEFAULT TRUE,
    priority INTEGER DEFAULT 0, -- Приоритет выполнения (меньше = выше приоритет)
    model_id UUID REFERENCES models(id) ON DELETE CASCADE, -- Если NULL, применяется ко всем моделям
    data_source_id UUID REFERENCES data_sources(id) ON DELETE CASCADE, -- Если NULL, применяется ко всем источникам
    tenant_id UUID,
    created_by UUID,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by UUID,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT data_cleansing_rules_type_check CHECK (rule_type IN ('VALIDATION', 'NORMALIZATION', 'DEDUPLICATION', 'FILTERING')),
    CONSTRAINT data_cleansing_rules_applies_to_check CHECK (applies_to IN ('ALL', 'RAW_DATA', 'MAPPED_DATA', 'TRANSFORMED_DATA'))
);

CREATE INDEX idx_data_cleansing_rules_model ON data_cleansing_rules(model_id);
CREATE INDEX idx_data_cleansing_rules_data_source ON data_cleansing_rules(data_source_id);
CREATE INDEX idx_data_cleansing_rules_tenant_id ON data_cleansing_rules(tenant_id);
CREATE INDEX idx_data_cleansing_rules_is_active ON data_cleansing_rules(is_active);
CREATE INDEX idx_data_cleansing_rules_priority ON data_cleansing_rules(priority);

COMMENT ON TABLE data_cleansing_rules IS 'Правила очистки данных в процессе обработки';
COMMENT ON COLUMN data_cleansing_rules.rule_type IS 'Тип правила: VALIDATION, NORMALIZATION, DEDUPLICATION, FILTERING';
COMMENT ON COLUMN data_cleansing_rules.applies_to IS 'К какому этапу применяется: ALL, RAW_DATA, MAPPED_DATA, TRANSFORMED_DATA';
COMMENT ON COLUMN data_cleansing_rules.rule_config IS 'JSON конфигурация правила (зависит от типа)';
COMMENT ON COLUMN data_cleansing_rules.priority IS 'Приоритет выполнения (меньше = выше приоритет)';

-- Таблица для истории применения правил очистки
CREATE TABLE IF NOT EXISTS data_cleansing_executions (
    id UUID PRIMARY KEY ,
    cleansing_rule_id UUID REFERENCES data_cleansing_rules(id) ON DELETE CASCADE,
    raw_data_record_id UUID REFERENCES raw_data_records(id) ON DELETE SET NULL,
    mapping_execution_id UUID REFERENCES mapping_executions(id) ON DELETE SET NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING', -- PENDING, APPLIED, SKIPPED, ERROR
    input_data VARCHAR(100000), -- Входные данные as JSON
    output_data VARCHAR(100000), -- Выходные данные после очистки as JSON
    changes_applied VARCHAR(10000), -- Изменения, примененные правилом as JSON
    error_message TEXT,
    execution_metadata VARCHAR(10000), -- Метаданные выполнения as JSON
    tenant_id UUID,
    executed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT data_cleansing_executions_status_check CHECK (status IN ('PENDING', 'APPLIED', 'SKIPPED', 'ERROR'))
);

CREATE INDEX idx_data_cleansing_executions_rule ON data_cleansing_executions(cleansing_rule_id);
CREATE INDEX idx_data_cleansing_executions_raw_data ON data_cleansing_executions(raw_data_record_id);
CREATE INDEX idx_data_cleansing_executions_mapping ON data_cleansing_executions(mapping_execution_id);
CREATE INDEX idx_data_cleansing_executions_status ON data_cleansing_executions(status);
CREATE INDEX idx_data_cleansing_executions_tenant_id ON data_cleansing_executions(tenant_id);
CREATE INDEX idx_data_cleansing_executions_executed_at ON data_cleansing_executions(executed_at DESC);

COMMENT ON TABLE data_cleansing_executions IS 'История применения правил очистки данных';
COMMENT ON COLUMN data_cleansing_executions.input_data IS 'Входные данные до применения правила';
COMMENT ON COLUMN data_cleansing_executions.output_data IS 'Выходные данные после применения правила';
COMMENT ON COLUMN data_cleansing_executions.changes_applied IS 'Описание изменений, примененных правилом';
