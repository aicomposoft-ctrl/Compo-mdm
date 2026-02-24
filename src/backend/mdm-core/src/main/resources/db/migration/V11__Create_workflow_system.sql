-- V11: Create Workflow System
-- Description: Creates tables for workflow and approval processes
-- Includes: workflows, workflow_steps, change_requests, workflow_instances, workflow_approvals
-- Compatible with both PostgreSQL and H2

-- Workflows table
CREATE TABLE workflows (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    description TEXT,
    status VARCHAR(50) NOT NULL DEFAULT 'INACTIVE',
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT workflows_model_name_unique UNIQUE (model_id, name)
);

CREATE INDEX idx_workflows_model ON workflows(model_id);
CREATE INDEX idx_workflows_status ON workflows(status);
CREATE INDEX idx_workflows_created_by ON workflows(created_by);

-- Workflow Steps table
CREATE TABLE workflow_steps (
    id UUID PRIMARY KEY,
    workflow_id UUID NOT NULL REFERENCES workflows(id) ON DELETE CASCADE,
    step_order INTEGER NOT NULL,
    role_id UUID NOT NULL REFERENCES roles(id),
    action_type VARCHAR(50) NOT NULL,
    is_required BOOLEAN DEFAULT TRUE,
    can_delegate BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT workflow_steps_workflow_order_unique UNIQUE (workflow_id, step_order)
);

CREATE INDEX idx_workflow_steps_workflow ON workflow_steps(workflow_id);
CREATE INDEX idx_workflow_steps_role ON workflow_steps(role_id);
CREATE INDEX idx_workflow_steps_order ON workflow_steps(workflow_id, step_order);

-- Change Requests table
CREATE TABLE change_requests (
    id UUID PRIMARY KEY,
    record_id UUID NOT NULL REFERENCES records(id) ON DELETE CASCADE,
    changes TEXT NOT NULL,
    reason TEXT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    requested_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_change_requests_record ON change_requests(record_id);
CREATE INDEX idx_change_requests_status ON change_requests(status);
CREATE INDEX idx_change_requests_requested_by ON change_requests(requested_by);
CREATE INDEX idx_change_requests_created_at ON change_requests(created_at);

-- Workflow Instances table
CREATE TABLE workflow_instances (
    id UUID PRIMARY KEY,
    workflow_id UUID NOT NULL REFERENCES workflows(id),
    change_request_id UUID NOT NULL REFERENCES change_requests(id),
    record_id UUID NOT NULL REFERENCES records(id),
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    current_step INTEGER,
    started_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_workflow_instances_workflow ON workflow_instances(workflow_id);
CREATE INDEX idx_workflow_instances_change_request ON workflow_instances(change_request_id);
CREATE INDEX idx_workflow_instances_record ON workflow_instances(record_id);
CREATE INDEX idx_workflow_instances_status ON workflow_instances(status);
-- Note: Partial index for active instances (WHERE clause) is PostgreSQL-specific
-- For H2 compatibility, we use a regular index
CREATE INDEX idx_workflow_instances_record_status ON workflow_instances(record_id, status);

-- Workflow Approvals table
CREATE TABLE workflow_approvals (
    id UUID PRIMARY KEY,
    instance_id UUID NOT NULL REFERENCES workflow_instances(id) ON DELETE CASCADE,
    step_id UUID NOT NULL REFERENCES workflow_steps(id),
    approver_id UUID NOT NULL REFERENCES users(id),
    status VARCHAR(50) NOT NULL,
    comment TEXT,
    approved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_workflow_approvals_instance ON workflow_approvals(instance_id);
CREATE INDEX idx_workflow_approvals_step ON workflow_approvals(step_id);
CREATE INDEX idx_workflow_approvals_approver ON workflow_approvals(approver_id);
CREATE INDEX idx_workflow_approvals_status ON workflow_approvals(status);
