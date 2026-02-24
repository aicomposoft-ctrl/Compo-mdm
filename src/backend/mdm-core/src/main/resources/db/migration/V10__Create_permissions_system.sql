-- V10: Create Permissions System
-- Description: Creates tables for granular permissions system
-- Includes: permissions, roles, role_permissions, user_roles, model_permissions, role_delegations
-- Compatible with both PostgreSQL and H2

-- Permissions table
CREATE TABLE permissions (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    resource_type VARCHAR(50) NOT NULL,
    action VARCHAR(50) NOT NULL,
    description TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT permissions_resource_action_unique UNIQUE (resource_type, action)
);

CREATE INDEX idx_permissions_resource_type ON permissions(resource_type);
CREATE INDEX idx_permissions_action ON permissions(action);
CREATE INDEX idx_permissions_name ON permissions(name);

-- Roles table
CREATE TABLE roles (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_roles_name ON roles(name);

-- Role-Permission junction table
CREATE TABLE role_permissions (
    id UUID PRIMARY KEY,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT role_permissions_unique UNIQUE (role_id, permission_id)
);

CREATE INDEX idx_role_permissions_role ON role_permissions(role_id);
CREATE INDEX idx_role_permissions_permission ON role_permissions(permission_id);

-- User-Role junction table
CREATE TABLE user_roles (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    assigned_by UUID REFERENCES users(id),
    CONSTRAINT user_roles_unique UNIQUE (user_id, role_id)
);

CREATE INDEX idx_user_roles_user ON user_roles(user_id);
CREATE INDEX idx_user_roles_role ON user_roles(role_id);
CREATE INDEX idx_user_roles_assigned_by ON user_roles(assigned_by);

-- Model permissions table (permissions at model level)
CREATE TABLE model_permissions (
    id UUID PRIMARY KEY,
    model_id UUID NOT NULL REFERENCES models(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permissions TEXT NOT NULL, -- JSON array: ["RECORD:READ", "RECORD:UPDATE"]
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT model_permissions_unique UNIQUE (model_id, role_id)
);

CREATE INDEX idx_model_permissions_model ON model_permissions(model_id);
CREATE INDEX idx_model_permissions_role ON model_permissions(role_id);

-- Role delegations table
CREATE TABLE role_delegations (
    id UUID PRIMARY KEY,
    delegator_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    delegatee_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    start_date TIMESTAMP NOT NULL,
    end_date TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMP,
    CONSTRAINT role_delegations_dates_check CHECK (end_date > start_date)
);

CREATE INDEX idx_role_delegations_delegator ON role_delegations(delegator_id);
CREATE INDEX idx_role_delegations_delegatee ON role_delegations(delegatee_id);
CREATE INDEX idx_role_delegations_role ON role_delegations(role_id);
CREATE INDEX idx_role_delegations_dates ON role_delegations(start_date, end_date);
CREATE INDEX idx_role_delegations_active ON role_delegations(start_date, end_date, revoked_at);

-- Insert predefined permissions
-- Using explicit UUIDs for compatibility with both PostgreSQL and H2
INSERT INTO permissions (id, name, resource_type, action, description) VALUES
-- Model permissions
('10000000-0000-0000-0000-000000000001', 'MODEL:CREATE', 'MODEL', 'CREATE', 'Создание моделей данных'),
('10000000-0000-0000-0000-000000000002', 'MODEL:READ', 'MODEL', 'READ', 'Чтение моделей данных'),
('10000000-0000-0000-0000-000000000003', 'MODEL:UPDATE', 'MODEL', 'UPDATE', 'Изменение моделей данных'),
('10000000-0000-0000-0000-000000000004', 'MODEL:DELETE', 'MODEL', 'DELETE', 'Удаление моделей данных'),

-- Record permissions
('20000000-0000-0000-0000-000000000001', 'RECORD:CREATE', 'RECORD', 'CREATE', 'Создание записей'),
('20000000-0000-0000-0000-000000000002', 'RECORD:READ', 'RECORD', 'READ', 'Чтение записей'),
('20000000-0000-0000-0000-000000000003', 'RECORD:UPDATE', 'RECORD', 'UPDATE', 'Изменение записей'),
('20000000-0000-0000-0000-000000000004', 'RECORD:DELETE', 'RECORD', 'DELETE', 'Удаление записей'),
('20000000-0000-0000-0000-000000000005', 'RECORD:APPROVE', 'RECORD', 'APPROVE', 'Утверждение изменений записей'),
('20000000-0000-0000-0000-000000000006', 'RECORD:EXPORT', 'RECORD', 'EXPORT', 'Экспорт записей'),
('20000000-0000-0000-0000-000000000007', 'RECORD:IMPORT', 'RECORD', 'IMPORT', 'Импорт записей'),

-- Taxonomy permissions
('30000000-0000-0000-0000-000000000001', 'TAXONOMY:CREATE', 'TAXONOMY', 'CREATE', 'Создание таксономий'),
('30000000-0000-0000-0000-000000000002', 'TAXONOMY:READ', 'TAXONOMY', 'READ', 'Чтение таксономий'),
('30000000-0000-0000-0000-000000000003', 'TAXONOMY:UPDATE', 'TAXONOMY', 'UPDATE', 'Изменение таксономий'),
('30000000-0000-0000-0000-000000000004', 'TAXONOMY:DELETE', 'TAXONOMY', 'DELETE', 'Удаление таксономий'),

-- Hierarchy permissions
('40000000-0000-0000-0000-000000000001', 'HIERARCHY:CREATE', 'HIERARCHY', 'CREATE', 'Создание иерархий'),
('40000000-0000-0000-0000-000000000002', 'HIERARCHY:READ', 'HIERARCHY', 'READ', 'Чтение иерархий'),
('40000000-0000-0000-0000-000000000003', 'HIERARCHY:UPDATE', 'HIERARCHY', 'UPDATE', 'Изменение иерархий'),
('40000000-0000-0000-0000-000000000004', 'HIERARCHY:DELETE', 'HIERARCHY', 'DELETE', 'Удаление иерархий'),

-- User permissions
('50000000-0000-0000-0000-000000000001', 'USER:CREATE', 'USER', 'CREATE', 'Создание пользователей'),
('50000000-0000-0000-0000-000000000002', 'USER:READ', 'USER', 'READ', 'Чтение пользователей'),
('50000000-0000-0000-0000-000000000003', 'USER:UPDATE', 'USER', 'UPDATE', 'Изменение пользователей'),
('50000000-0000-0000-0000-000000000004', 'USER:DELETE', 'USER', 'DELETE', 'Удаление пользователей'),

-- Data Source permissions
('60000000-0000-0000-0000-000000000001', 'DATA_SOURCE:CREATE', 'DATA_SOURCE', 'CREATE', 'Создание источников данных'),
('60000000-0000-0000-0000-000000000002', 'DATA_SOURCE:READ', 'DATA_SOURCE', 'READ', 'Чтение источников данных'),
('60000000-0000-0000-0000-000000000003', 'DATA_SOURCE:UPDATE', 'DATA_SOURCE', 'UPDATE', 'Изменение источников данных'),
('60000000-0000-0000-0000-000000000004', 'DATA_SOURCE:DELETE', 'DATA_SOURCE', 'DELETE', 'Удаление источников данных'),

-- Workflow permissions
('70000000-0000-0000-0000-000000000001', 'WORKFLOW:CREATE', 'WORKFLOW', 'CREATE', 'Создание workflow'),
('70000000-0000-0000-0000-000000000002', 'WORKFLOW:READ', 'WORKFLOW', 'READ', 'Чтение workflow'),
('70000000-0000-0000-0000-000000000003', 'WORKFLOW:UPDATE', 'WORKFLOW', 'UPDATE', 'Изменение workflow'),
('70000000-0000-0000-0000-000000000004', 'WORKFLOW:DELETE', 'WORKFLOW', 'DELETE', 'Удаление workflow'),

-- Audit Log permissions
('80000000-0000-0000-0000-000000000001', 'AUDIT_LOG:READ', 'AUDIT_LOG', 'READ', 'Чтение журнала аудита');

-- Insert predefined roles
INSERT INTO roles (id, name, description) VALUES
('a0000000-0000-0000-0000-000000000001', 'ADMIN', 'Администратор системы - полный доступ ко всем ресурсам'),
('a0000000-0000-0000-0000-000000000002', 'DATA_OWNER', 'Владелец данных - может управлять моделями и записями'),
('a0000000-0000-0000-0000-000000000003', 'DATA_STEWARD', 'Администратор данных - может изменять данные, но не утверждать'),
('a0000000-0000-0000-0000-000000000004', 'DATA_VIEWER', 'Просмотрщик данных - только чтение'),
('a0000000-0000-0000-0000-000000000005', 'USER', 'Базовый пользователь');

-- Assign permissions to ADMIN role (all permissions)
-- Valid UUID format: 8-4-4-4-12 hex digits. Use LPAD for correct format.
INSERT INTO role_permissions (id, role_id, permission_id)
SELECT 
    CAST(('b1000000-0000-0000-0000-' || LPAD(CAST(ROW_NUMBER() OVER() AS VARCHAR), 12, '0')) AS UUID),
    r.id, 
    p.id
FROM roles r, permissions p
WHERE r.name = 'ADMIN';

-- Assign permissions to DATA_OWNER role
INSERT INTO role_permissions (id, role_id, permission_id)
SELECT 
    CAST(('c1000000-0000-0000-0000-' || LPAD(CAST(ROW_NUMBER() OVER() AS VARCHAR), 12, '0')) AS UUID),
    r.id, 
    p.id
FROM roles r, permissions p
WHERE r.name = 'DATA_OWNER'
  AND p.name IN (
    'MODEL:CREATE', 'MODEL:READ', 'MODEL:UPDATE', 'MODEL:DELETE',
    'RECORD:CREATE', 'RECORD:READ', 'RECORD:UPDATE', 'RECORD:DELETE', 'RECORD:APPROVE',
    'RECORD:EXPORT', 'RECORD:IMPORT',
    'TAXONOMY:CREATE', 'TAXONOMY:READ', 'TAXONOMY:UPDATE', 'TAXONOMY:DELETE',
    'HIERARCHY:CREATE', 'HIERARCHY:READ', 'HIERARCHY:UPDATE', 'HIERARCHY:DELETE',
    'DATA_SOURCE:CREATE', 'DATA_SOURCE:READ', 'DATA_SOURCE:UPDATE', 'DATA_SOURCE:DELETE'
  );

-- Assign permissions to DATA_STEWARD role
INSERT INTO role_permissions (id, role_id, permission_id)
SELECT 
    CAST(('d1000000-0000-0000-0000-' || LPAD(CAST(ROW_NUMBER() OVER() AS VARCHAR), 12, '0')) AS UUID),
    r.id, 
    p.id
FROM roles r, permissions p
WHERE r.name = 'DATA_STEWARD'
  AND p.name IN (
    'MODEL:READ',
    'RECORD:CREATE', 'RECORD:READ', 'RECORD:UPDATE', 'RECORD:DELETE',
    'RECORD:EXPORT', 'RECORD:IMPORT',
    'TAXONOMY:READ', 'TAXONOMY:UPDATE',
    'HIERARCHY:READ', 'HIERARCHY:UPDATE',
    'DATA_SOURCE:READ'
  );

-- Assign permissions to DATA_VIEWER role
INSERT INTO role_permissions (id, role_id, permission_id)
SELECT 
    CAST(('e1000000-0000-0000-0000-' || LPAD(CAST(ROW_NUMBER() OVER() AS VARCHAR), 12, '0')) AS UUID),
    r.id, 
    p.id
FROM roles r, permissions p
WHERE r.name = 'DATA_VIEWER'
  AND p.name IN (
    'MODEL:READ',
    'RECORD:READ',
    'RECORD:EXPORT',
    'TAXONOMY:READ',
    'HIERARCHY:READ',
    'DATA_SOURCE:READ'
  );

-- Assign permissions to USER role (minimal permissions)
INSERT INTO role_permissions (id, role_id, permission_id)
SELECT 
    CAST(('f1000000-0000-0000-0000-' || LPAD(CAST(ROW_NUMBER() OVER() AS VARCHAR), 12, '0')) AS UUID),
    r.id, 
    p.id
FROM roles r, permissions p
WHERE r.name = 'USER'
  AND p.name IN (
    'MODEL:READ',
    'RECORD:READ'
  );
