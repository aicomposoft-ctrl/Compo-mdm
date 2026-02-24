-- Миграция для источников данных (Data Sources)
CREATE TABLE IF NOT EXISTS data_sources (
    id UUID PRIMARY KEY ,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    source_type VARCHAR(50) NOT NULL, -- FILE, DATABASE, API, STREAM
    connection_config VARCHAR(10000), -- Конфигурация подключения (credentials, URLs, etc.) as JSON string
    metadata VARCHAR(10000), -- Метаданные источника (schema, format, encoding, etc.) as JSON string
    status VARCHAR(50) NOT NULL DEFAULT 'INACTIVE', -- INACTIVE, ACTIVE, ERROR, PAUSED
    last_sync_at TIMESTAMP,
    sync_schedule VARCHAR(255), -- Cron expression для расписания синхронизации
    tenant_id UUID,
    created_by UUID,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by UUID,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT data_sources_source_type_check CHECK (source_type IN ('FILE', 'DATABASE', 'API', 'STREAM')),
    CONSTRAINT data_sources_status_check CHECK (status IN ('INACTIVE', 'ACTIVE', 'ERROR', 'PAUSED'))
);

CREATE INDEX idx_data_sources_tenant_id ON data_sources(tenant_id);
CREATE INDEX idx_data_sources_status ON data_sources(status);
CREATE INDEX idx_data_sources_source_type ON data_sources(source_type);
CREATE INDEX idx_data_sources_created_at ON data_sources(created_at);

COMMENT ON TABLE data_sources IS 'Источники данных для импорта и синхронизации';
COMMENT ON COLUMN data_sources.source_type IS 'Тип источника: FILE, DATABASE, API, STREAM';
COMMENT ON COLUMN data_sources.connection_config IS 'JSON конфигурация подключения (credentials, URLs, paths)';
COMMENT ON COLUMN data_sources.metadata IS 'Метаданные источника (schema, format, encoding, delimiter, etc.)';
COMMENT ON COLUMN data_sources.status IS 'Статус источника: INACTIVE, ACTIVE, ERROR, PAUSED';
COMMENT ON COLUMN data_sources.sync_schedule IS 'Расписание синхронизации в формате Cron';
