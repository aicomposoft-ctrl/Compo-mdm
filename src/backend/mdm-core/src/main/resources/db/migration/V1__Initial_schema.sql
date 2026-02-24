-- MDM Core Database Schema
-- Version: 1.0
-- Description: Initial schema for MDM system

-- Enable UUID extension (PostgreSQL only, H2 supports UUID natively)
-- For PostgreSQL: CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
-- For H2: UUID support is built-in, no extension needed

-- Models table
CREATE TABLE models (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    version INTEGER NOT NULL DEFAULT 1,
    tenant_id UUID,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID,
    updated_by UUID,
    CONSTRAINT models_name_unique UNIQUE (tenant_id, name)
);

CREATE INDEX idx_models_tenant ON models(tenant_id);
CREATE INDEX idx_models_name ON models(name);

-- Attributes table
CREATE TABLE attributes (
    id UUID PRIMARY KEY ,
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
    -- CHECK constraint removed for H2 compatibility
    -- Type validation is handled at application level
);

CREATE INDEX idx_attributes_model ON attributes(model_id);
CREATE INDEX idx_attributes_reference_model ON attributes(reference_model_id);

-- Records table
CREATE TABLE records (
    id UUID PRIMARY KEY ,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    tenant_id UUID,
    data TEXT NOT NULL,
    version INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(50) DEFAULT 'draft',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID,
    updated_by UUID
);

CREATE INDEX idx_records_model ON records(model_id);
CREATE INDEX idx_records_tenant ON records(tenant_id);
CREATE INDEX idx_records_status ON records(status);
-- GIN index not supported in H2, using regular index
CREATE INDEX idx_records_data ON records(data);

-- Record Versions table
CREATE TABLE record_versions (
    id UUID PRIMARY KEY ,
    record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    version INTEGER NOT NULL,
    data TEXT NOT NULL,
    changed_fields TEXT, -- JSON array or details as string
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID,
    CONSTRAINT record_versions_unique UNIQUE (record_id, version)
);

CREATE INDEX idx_record_versions_record ON record_versions(record_id);

-- Taxonomies table
CREATE TABLE taxonomies (
    id UUID PRIMARY KEY ,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    tenant_id UUID,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID,
    CONSTRAINT taxonomies_name_unique UNIQUE (tenant_id, name)
);

CREATE INDEX idx_taxonomies_model ON taxonomies(model_id);
CREATE INDEX idx_taxonomies_tenant ON taxonomies(tenant_id);

-- Taxonomy Categories table
CREATE TABLE taxonomy_categories (
    id UUID PRIMARY KEY ,
    taxonomy_id UUID NOT NULL REFERENCES taxonomies(id) ON DELETE CASCADE,
    parent_id UUID REFERENCES taxonomy_categories(id),
    name VARCHAR(255) NOT NULL,
    description TEXT,
    code VARCHAR(100),
    level INTEGER NOT NULL DEFAULT 0,
    path TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT taxonomy_categories_name_unique UNIQUE (taxonomy_id, name)
);

CREATE INDEX idx_taxonomy_categories_taxonomy ON taxonomy_categories(taxonomy_id);
CREATE INDEX idx_taxonomy_categories_parent ON taxonomy_categories(parent_id);
CREATE INDEX idx_taxonomy_categories_path ON taxonomy_categories(path);

-- Record Taxonomy Assignments table
CREATE TABLE record_taxonomy_assignments (
    id UUID PRIMARY KEY ,
    record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    category_id UUID NOT NULL REFERENCES taxonomy_categories(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by UUID,
    CONSTRAINT record_taxonomy_unique UNIQUE (record_id, category_id)
);

CREATE INDEX idx_record_taxonomy_record ON record_taxonomy_assignments(record_id);
CREATE INDEX idx_record_taxonomy_category ON record_taxonomy_assignments(category_id);

-- Record Hierarchies table
CREATE TABLE record_hierarchies (
    id UUID PRIMARY KEY ,
    record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    parent_record_id UUID REFERENCES records(id) ON DELETE SET NULL,
    hierarchy_type VARCHAR(50),
    level INTEGER NOT NULL DEFAULT 0,
    path TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT record_hierarchies_unique UNIQUE (record_id, hierarchy_type)
);

CREATE INDEX idx_record_hierarchies_record ON record_hierarchies(record_id);
CREATE INDEX idx_record_hierarchies_parent ON record_hierarchies(parent_record_id);
CREATE INDEX idx_record_hierarchies_type ON record_hierarchies(hierarchy_type);
CREATE INDEX idx_record_hierarchies_path ON record_hierarchies(path);

-- Record Hierarchy Parents table (for multi-parent hierarchies)
CREATE TABLE record_hierarchy_parents (
    id UUID PRIMARY KEY ,
    record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    parent_record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    hierarchy_type VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT record_hierarchy_parents_unique UNIQUE (record_id, parent_record_id, hierarchy_type)
);

CREATE INDEX idx_record_hierarchy_parents_record ON record_hierarchy_parents(record_id);
CREATE INDEX idx_record_hierarchy_parents_parent ON record_hierarchy_parents(parent_record_id);
CREATE INDEX idx_record_hierarchy_parents_type ON record_hierarchy_parents(hierarchy_type);

-- Triggers for updated_at (H2 compatible)
-- CREATE TRIGGER update_models_updated_at BEFORE UPDATE ON models
--     FOR EACH ROW SET updated_at = CURRENT_TIMESTAMP;

-- CREATE TRIGGER update_attributes_updated_at BEFORE UPDATE ON attributes
--     FOR EACH ROW SET updated_at = CURRENT_TIMESTAMP;

-- CREATE TRIGGER update_records_updated_at BEFORE UPDATE ON records
--     FOR EACH ROW SET updated_at = CURRENT_TIMESTAMP;

-- For other tables we also disable DB-level triggers in H2.
-- CREATE TRIGGER update_taxonomies_updated_at BEFORE UPDATE ON taxonomies
--     FOR EACH ROW SET updated_at = CURRENT_TIMESTAMP;
--
-- CREATE TRIGGER update_taxonomy_categories_updated_at BEFORE UPDATE ON taxonomy_categories
--     FOR EACH ROW SET updated_at = CURRENT_TIMESTAMP;
--
-- CREATE TRIGGER update_record_hierarchies_updated_at BEFORE UPDATE ON record_hierarchies
--     FOR EACH ROW SET updated_at = CURRENT_TIMESTAMP;
