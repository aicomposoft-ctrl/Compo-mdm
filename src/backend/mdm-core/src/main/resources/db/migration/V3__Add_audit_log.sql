-- Audit Log Table
-- Version: 3.0
-- Description: Add audit logging for all user actions

CREATE TABLE audit_log (
    id UUID PRIMARY KEY ,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    username VARCHAR(255),
    action_type VARCHAR(50) NOT NULL, -- CREATE, UPDATE, DELETE, VIEW, EXPORT, IMPORT, etc.
    entity_type VARCHAR(50) NOT NULL, -- MODEL, RECORD, ATTRIBUTE, TAXONOMY, USER, etc.
    entity_id UUID, -- ID of the affected entity
    entity_name VARCHAR(255), -- Name of the affected entity (for easier searching)
    model_id UUID REFERENCES models(id) ON DELETE SET NULL, -- For records, which model
    changes VARCHAR(100000), -- What changed (before/after for updates) as JSON
    ip_address VARCHAR(45), -- IPv4 or IPv6
    user_agent TEXT, -- Browser/client info
    tenant_id UUID,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT audit_log_action_type_check CHECK (action_type IN (
        'CREATE', 'UPDATE', 'DELETE', 'VIEW', 'EXPORT', 'IMPORT', 
        'LOGIN', 'LOGOUT', 'APPROVE', 'REJECT', 'RESTORE', 'MERGE'
    ))
);

CREATE INDEX idx_audit_log_user ON audit_log(user_id);
CREATE INDEX idx_audit_log_entity ON audit_log(entity_type, entity_id);
CREATE INDEX idx_audit_log_model ON audit_log(model_id);
CREATE INDEX idx_audit_log_action ON audit_log(action_type);
CREATE INDEX idx_audit_log_created_at ON audit_log(created_at DESC);
CREATE INDEX idx_audit_log_tenant ON audit_log(tenant_id);
-- Partial index with WHERE entity_name IS NOT NULL is PostgreSQL-specific and not supported in H2.
-- For local H2 profile we use a simple index on entity_name without a WHERE clause.
CREATE INDEX idx_audit_log_entity_name ON audit_log(entity_name);

-- Composite index for common queries
CREATE INDEX idx_audit_log_entity_type_action ON audit_log(entity_type, action_type, created_at DESC);
