-- The four VMS roles (system roles cannot be deleted or renamed).
INSERT INTO roles (name, display_name, description, system_role, created_at, updated_at) VALUES
 ('SUPER_ADMIN', 'Super Admin', 'Platform owner with approval and configuration authority', TRUE, NOW(6), NOW(6)),
 ('ADMIN',       'Admin',       'VMS-side operations: allocate, screen and coordinate',      TRUE, NOW(6), NOW(6)),
 ('VENDOR',      'Vendor',      'Staffing agency user: sourcing and submission',             TRUE, NOW(6), NOW(6)),
 ('CLIENT',      'Client',      'Client company user: requirements, interviews, offers',     TRUE, NOW(6), NOW(6));

-- Module 1 permissions
INSERT INTO permissions (code, description, module, created_at, updated_at) VALUES
 ('USER_VIEW',            'View and search users',                          'AUTH', NOW(6), NOW(6)),
 ('USER_CREATE',          'Create internal (Super Admin / Admin) users',    'AUTH', NOW(6), NOW(6)),
 ('USER_UPDATE',          'Edit user details and internal roles',           'AUTH', NOW(6), NOW(6)),
 ('USER_STATUS',          'Activate or deactivate user accounts',           'AUTH', NOW(6), NOW(6)),
 ('USER_UNLOCK',          'Unlock locked user accounts',                    'AUTH', NOW(6), NOW(6)),
 ('USER_RESET_PASSWORD',  'Set a temporary password for a user',            'AUTH', NOW(6), NOW(6)),
 ('ROLE_VIEW',            'View roles and their permissions',               'AUTH', NOW(6), NOW(6)),
 ('ROLE_MANAGE',          'Create, edit and delete roles',                  'AUTH', NOW(6), NOW(6)),
 ('PERMISSION_VIEW',      'View permissions',                               'AUTH', NOW(6), NOW(6)),
 ('PERMISSION_MANAGE',    'Create, edit and delete permissions',            'AUTH', NOW(6), NOW(6)),
 ('ROLE_PERMISSION_ASSIGN','Map permissions to roles',                      'AUTH', NOW(6), NOW(6)),
 ('SESSION_VIEW_ALL',     'View sessions and devices of any user',          'AUTH', NOW(6), NOW(6)),
 ('SESSION_REVOKE_ANY',   'Revoke sessions of any user',                    'AUTH', NOW(6), NOW(6)),
 ('SECURITY_EVENT_VIEW_ALL','View login history and security events of all users', 'AUTH', NOW(6), NOW(6));

-- SUPER_ADMIN is granted every permission (also enforced in code for permissions added later).
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.name = 'SUPER_ADMIN';

-- ADMIN: read-only visibility of users and roles ("Reports and audit: Limited").
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('USER_VIEW', 'ROLE_VIEW', 'PERMISSION_VIEW')
WHERE r.name = 'ADMIN';
