INSERT INTO permissions (id, code, name, description, created_by, updated_by)
SELECT gen_random_uuid(), code, name, description, 'system', 'system'
FROM (VALUES
    ('USER_CREATE', 'Create user', 'Create IAM user'),
    ('USER_READ', 'Read user', 'View IAM users'),
    ('USER_UPDATE', 'Update user', 'Update IAM user'),
    ('USER_DELETE', 'Delete user', 'Soft delete IAM user'),
    ('USER_LOCK', 'Lock user', 'Lock IAM user'),
    ('USER_UNLOCK', 'Unlock user', 'Unlock IAM user'),
    ('USER_RESET_PASSWORD', 'Reset user password', 'Reset IAM user password'),
    ('USER_ASSIGN_ROLE', 'Assign role to user', 'Grant or revoke user roles'),
    ('ROLE_CREATE', 'Create role', 'Create IAM role'),
    ('ROLE_READ', 'Read role', 'View IAM roles'),
    ('ROLE_UPDATE', 'Update role', 'Update IAM role'),
    ('ROLE_DELETE', 'Delete role', 'Soft delete IAM role'),
    ('ROLE_ASSIGN_PERMISSION', 'Assign permission to role', 'Grant or revoke role permissions'),
    ('PERMISSION_CREATE', 'Create permission', 'Create IAM permission'),
    ('PERMISSION_READ', 'Read permission', 'View IAM permissions'),
    ('PERMISSION_UPDATE', 'Update permission', 'Update IAM permission'),
    ('PERMISSION_DELETE', 'Delete permission', 'Soft delete IAM permission')
) AS p(code, name, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions existing WHERE LOWER(existing.code) = LOWER(p.code) AND existing.deleted = FALSE);

INSERT INTO roles (id, code, name, description, created_by, updated_by)
SELECT gen_random_uuid(), code, name, description, 'system', 'system'
FROM (VALUES
    ('USER_MANAGER', 'User Manager', 'Can manage IAM users'),
    ('SYSTEM_ADMIN', 'System Admin', 'Can manage IAM roles and permissions')
) AS r(code, name, description)
WHERE NOT EXISTS (SELECT 1 FROM roles existing WHERE LOWER(existing.code) = LOWER(r.code) AND existing.deleted = FALSE);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('USER_CREATE','USER_READ','USER_UPDATE','USER_DELETE','USER_LOCK','USER_UNLOCK','USER_RESET_PASSWORD','USER_ASSIGN_ROLE')
WHERE r.code = 'USER_MANAGER'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('ROLE_CREATE','ROLE_READ','ROLE_UPDATE','ROLE_DELETE','ROLE_ASSIGN_PERMISSION','PERMISSION_CREATE','PERMISSION_READ','PERMISSION_UPDATE','PERMISSION_DELETE')
WHERE r.code = 'SYSTEM_ADMIN'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
