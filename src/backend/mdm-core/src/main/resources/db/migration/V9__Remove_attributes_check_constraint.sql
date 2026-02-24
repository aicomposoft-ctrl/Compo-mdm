-- Remove CHECK constraint for H2 compatibility
-- Type validation is handled at application level

-- For H2, we cannot drop CHECK constraints directly, so we need to recreate the table
-- This migration will drop and recreate the attributes table without the CHECK constraint

-- Drop dependent objects first (if any)
-- Note: In H2, CASCADE will handle foreign keys automatically

-- Create backup table
CREATE TABLE IF NOT EXISTS attributes_backup AS SELECT * FROM attributes WHERE 1=0;

-- Copy data to backup (if table has data)
INSERT INTO attributes_backup SELECT * FROM attributes;

-- Drop the original table (CASCADE will handle foreign keys)
DROP TABLE IF EXISTS attributes CASCADE;

-- Recreate the table without the CHECK constraint
CREATE TABLE attributes (
    id UUID PRIMARY KEY,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL,
    required BOOLEAN DEFAULT FALSE,
    unique_constraint BOOLEAN DEFAULT FALSE,
    unit VARCHAR(50),
    reference_model_id UUID REFERENCES models(id),
    enum_values TEXT,
    composite_schema TEXT,
    default_value TEXT,
    validation_rules TEXT,
    description TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT attributes_model_name_unique UNIQUE (model_id, name)
);

-- Restore data from backup (if any)
INSERT INTO attributes SELECT * FROM attributes_backup;

-- Drop backup table
DROP TABLE IF EXISTS attributes_backup;

-- Recreate indexes
CREATE INDEX IF NOT EXISTS idx_attributes_model ON attributes(model_id);
CREATE INDEX IF NOT EXISTS idx_attributes_reference_model ON attributes(reference_model_id);
