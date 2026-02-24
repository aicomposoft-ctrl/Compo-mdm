-- Миграция для слоя необработанных данных (Raw Data Layer)
CREATE TABLE IF NOT EXISTS raw_data_records (
    id UUID PRIMARY KEY ,
    data_source_id UUID NOT NULL REFERENCES data_sources(id) ON DELETE CASCADE,
    raw_data VARCHAR(100000) NOT NULL, -- Исходные данные в формате источника as JSON
    metadata VARCHAR(10000), -- Метаданные о данных (schema, format, encoding, etc.) as JSON
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING', -- PENDING, PROCESSING, PROCESSED, ERROR, SKIPPED
    error_message TEXT, -- Сообщение об ошибке, если status = ERROR
    processed_at TIMESTAMP, -- Время обработки
    processed_record_id UUID REFERENCES records(id), -- Связь с обработанной записью (если создана)
    processing_metadata VARCHAR(10000), -- Метаданные обработки (mapping rules, transformations, etc.) as JSON
    tenant_id UUID,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT raw_data_records_status_check CHECK (status IN ('PENDING', 'PROCESSING', 'PROCESSED', 'ERROR', 'SKIPPED'))
);

CREATE INDEX idx_raw_data_records_data_source ON raw_data_records(data_source_id);
CREATE INDEX idx_raw_data_records_status ON raw_data_records(status);
CREATE INDEX idx_raw_data_records_created_at ON raw_data_records(created_at DESC);
CREATE INDEX idx_raw_data_records_processed_record ON raw_data_records(processed_record_id);
CREATE INDEX idx_raw_data_records_tenant_id ON raw_data_records(tenant_id);

COMMENT ON TABLE raw_data_records IS 'Слой необработанных данных - исходные данные из источников';
COMMENT ON COLUMN raw_data_records.raw_data IS 'Исходные данные в формате источника (JSON, CSV row, etc.)';
COMMENT ON COLUMN raw_data_records.metadata IS 'Метаданные о данных (schema, format, encoding, delimiter, etc.)';
COMMENT ON COLUMN raw_data_records.status IS 'Статус обработки: PENDING, PROCESSING, PROCESSED, ERROR, SKIPPED';
COMMENT ON COLUMN raw_data_records.processing_metadata IS 'Метаданные обработки (mapping rules, transformations applied)';
