-- V13: Create Data Quality System
-- Description: Creates tables for data quality metrics, scores, stewards, and improvement plans
-- Compatible with both PostgreSQL and H2

-- Data Quality Metrics table
CREATE TABLE data_quality_metrics (
    id UUID PRIMARY KEY,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL,
    weight DECIMAL(3,2) NOT NULL DEFAULT 0.0,
    config TEXT NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT data_quality_metrics_model_name_unique UNIQUE (model_id, name),
    CONSTRAINT data_quality_metrics_weight_check CHECK (weight >= 0.0 AND weight <= 1.0),
    CONSTRAINT data_quality_metrics_type_check CHECK (type IN (
        'COMPLETENESS', 'ACCURACY', 'CONSISTENCY', 'TIMELINESS', 'UNIQUENESS', 'VALIDITY'
    ))
);

CREATE INDEX idx_dq_metrics_model ON data_quality_metrics(model_id);
CREATE INDEX idx_dq_metrics_type ON data_quality_metrics(type);
CREATE INDEX idx_dq_metrics_active ON data_quality_metrics(model_id, is_active);

-- Data Quality Scores table
CREATE TABLE data_quality_scores (
    id UUID PRIMARY KEY,
    record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    overall_score DECIMAL(5,2) NOT NULL,
    metric_scores TEXT NOT NULL,
    calculated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT data_quality_scores_record_unique UNIQUE (record_id),
    CONSTRAINT data_quality_scores_overall_check CHECK (overall_score >= 0.0 AND overall_score <= 100.0)
);

CREATE INDEX idx_dq_scores_record ON data_quality_scores(record_id);
CREATE INDEX idx_dq_scores_model ON data_quality_scores(model_id);
CREATE INDEX idx_dq_scores_calculated ON data_quality_scores(calculated_at DESC);
CREATE INDEX idx_dq_scores_overall ON data_quality_scores(model_id, overall_score);

-- Data Stewards table
CREATE TABLE data_stewards (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    business_unit_id UUID,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    assigned_by UUID REFERENCES users(id),
    CONSTRAINT data_stewards_user_model_unique UNIQUE (user_id, model_id)
);

CREATE INDEX idx_data_stewards_user ON data_stewards(user_id);
CREATE INDEX idx_data_stewards_model ON data_stewards(model_id);

-- Quality Improvement Plans table
CREATE TABLE quality_improvement_plans (
    id UUID PRIMARY KEY,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT quality_plans_model_name_unique UNIQUE (model_id, name),
    CONSTRAINT quality_plans_status_check CHECK (status IN ('DRAFT', 'ACTIVE', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_quality_plans_model ON quality_improvement_plans(model_id);
CREATE INDEX idx_quality_plans_status ON quality_improvement_plans(status);
CREATE INDEX idx_quality_plans_created_by ON quality_improvement_plans(created_by);

-- Quality Improvement Tasks table
CREATE TABLE quality_improvement_tasks (
    id UUID PRIMARY KEY,
    plan_id UUID NOT NULL REFERENCES quality_improvement_plans(id) ON DELETE CASCADE,
    description TEXT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    assigned_to UUID REFERENCES users(id),
    due_date DATE,
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT quality_tasks_status_check CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_quality_tasks_plan ON quality_improvement_tasks(plan_id);
CREATE INDEX idx_quality_tasks_assigned ON quality_improvement_tasks(assigned_to);
CREATE INDEX idx_quality_tasks_status ON quality_improvement_tasks(status);
CREATE INDEX idx_quality_tasks_due_date ON quality_improvement_tasks(due_date);
