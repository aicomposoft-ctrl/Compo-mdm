-- Saved Filters (Presets) for Records Search
-- Version: 2.0
-- Description: Add support for saving and reusing search filters

-- Users table (if not exists - created by JPA)
CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY ,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    tenant_id UUID,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);

-- Saved Filters table
CREATE TABLE saved_filters (
    id UUID PRIMARY KEY ,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    filters VARCHAR(10000) NOT NULL, -- SearchRecordsParams as JSON
    is_shared BOOLEAN DEFAULT FALSE, -- Can other users see this filter
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT saved_filters_user_model_name_unique UNIQUE (user_id, model_id, name)
);

CREATE INDEX idx_saved_filters_model ON saved_filters(model_id);
CREATE INDEX idx_saved_filters_user ON saved_filters(user_id);
-- Partial index with WHERE is_shared = TRUE is PostgreSQL-specific and not supported in H2.
-- For local H2 profile we use a simple index on is_shared without a WHERE clause.
CREATE INDEX idx_saved_filters_shared ON saved_filters(is_shared);

-- Trigger for updated_at (PostgreSQL-style; disabled for H2)
-- In PostgreSQL we would maintain updated_at via BEFORE UPDATE trigger.
-- H2 expects triggers invoking Java code via CALL, so for local profile we
-- rely on application-level updates and keep this trigger commented out.
-- CREATE TRIGGER update_saved_filters_updated_at BEFORE UPDATE ON saved_filters
--     FOR EACH ROW SET updated_at = CURRENT_TIMESTAMP;
