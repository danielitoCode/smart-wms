-- Test-only identities for the isolated smart-wms-r2-e2e PostgreSQL volume.
-- Password for all three lab accounts: admin (never use outside this DB).
-- Idempotent: Start-R2E2E.ps1 reapplies this after API pytest reseeds the DB.
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Do not assume warehouse_id=1: SERIAL values can differ, and a failed or
-- intentionally minimal seed may leave the E2E database without a warehouse.
INSERT INTO warehouses (warehouse_code, warehouse_name, address)
VALUES ('WH-R2-E2E', 'R2 E2E Test Warehouse', 'Local isolated test environment')
ON CONFLICT (warehouse_code) DO NOTHING;

-- Keep the harness self-contained even when the optional demo seed has not
-- populated its default admin identity.
INSERT INTO users (
    username, password_hash, full_name, role, warehouse_id,
    warehouse_ids, allowed_functions, must_change_password, external_id
)
VALUES (
    'admin', crypt('admin', gen_salt('bf')), 'R2 E2E Administrator',
    'ADMIN',
    (SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E'),
    ARRAY[(SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E')],
    '{}', FALSE, gen_random_uuid()
)
ON CONFLICT (username) DO UPDATE SET
    password_hash = EXCLUDED.password_hash,
    full_name = EXCLUDED.full_name,
    role = 'ADMIN',
    warehouse_id = EXCLUDED.warehouse_id,
    warehouse_ids = EXCLUDED.warehouse_ids,
    must_change_password = FALSE;

INSERT INTO users (
    username, password_hash, full_name, role, warehouse_id,
    warehouse_ids, allowed_functions, must_change_password, external_id
)
VALUES (
    'r2_user', crypt('admin', gen_salt('bf')), 'R2 E2E Receiving User',
    'USER',
    (SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E'),
    ARRAY[(SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E')],
    '{receive}', FALSE, gen_random_uuid()
)
ON CONFLICT (username) DO UPDATE SET
    password_hash = EXCLUDED.password_hash,
    full_name = EXCLUDED.full_name,
    role = EXCLUDED.role,
    warehouse_id = EXCLUDED.warehouse_id,
    warehouse_ids = EXCLUDED.warehouse_ids,
    allowed_functions = EXCLUDED.allowed_functions,
    must_change_password = FALSE;

DELETE FROM user_page_permissions
WHERE user_id = (SELECT user_id FROM users WHERE username = 'r2_user');
INSERT INTO user_page_permissions (user_id, page_key)
SELECT user_id, 'receiving' FROM users WHERE username = 'r2_user';

INSERT INTO users (
    username, password_hash, full_name, role, warehouse_id,
    warehouse_ids, allowed_functions, must_change_password, external_id
)
VALUES (
    'r2_limited', crypt('admin', gen_salt('bf')), 'R2 E2E Limited User',
    'USER',
    (SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E'),
    ARRAY[(SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E')],
    '{}', FALSE, gen_random_uuid()
)
ON CONFLICT (username) DO UPDATE SET
    password_hash = EXCLUDED.password_hash,
    full_name = EXCLUDED.full_name,
    role = EXCLUDED.role,
    warehouse_id = EXCLUDED.warehouse_id,
    warehouse_ids = EXCLUDED.warehouse_ids,
    allowed_functions = EXCLUDED.allowed_functions,
    must_change_password = FALSE;

DELETE FROM user_page_permissions
WHERE user_id = (SELECT user_id FROM users WHERE username = 'r2_limited');

-- A page-visible approver without the action grant proves that opening the
-- count-approvals route does not implicitly authorize adjustment reads/reviews.
INSERT INTO users (
    username, password_hash, full_name, role, warehouse_id,
    warehouse_ids, allowed_functions, must_change_password, external_id
)
VALUES (
    'r2_approvals_limited', crypt('admin', gen_salt('bf')), 'R2 E2E Approvals Read-Only',
    'USER',
    (SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E'),
    ARRAY[(SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E')],
    '{}', FALSE, gen_random_uuid()
)
ON CONFLICT (username) DO UPDATE SET
    password_hash = EXCLUDED.password_hash,
    full_name = EXCLUDED.full_name,
    role = EXCLUDED.role,
    warehouse_id = EXCLUDED.warehouse_id,
    warehouse_ids = EXCLUDED.warehouse_ids,
    allowed_functions = EXCLUDED.allowed_functions,
    must_change_password = FALSE;

DELETE FROM user_page_permissions
WHERE user_id = (SELECT user_id FROM users WHERE username = 'r2_approvals_limited');
INSERT INTO user_page_permissions (user_id, page_key)
SELECT user_id, 'count-approvals' FROM users WHERE username = 'r2_approvals_limited';

-- This account starts with both grants. The E2E revocation case removes only
-- adjustments from the isolated database, then checks the next /me refresh.
INSERT INTO users (
    username, password_hash, full_name, role, warehouse_id,
    warehouse_ids, allowed_functions, must_change_password, external_id
)
VALUES (
    'r2_approver', crypt('admin', gen_salt('bf')), 'R2 E2E Count Approver',
    'USER',
    (SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E'),
    ARRAY[(SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E')],
    '{}', FALSE, gen_random_uuid()
)
ON CONFLICT (username) DO UPDATE SET
    password_hash = EXCLUDED.password_hash,
    full_name = EXCLUDED.full_name,
    role = EXCLUDED.role,
    warehouse_id = EXCLUDED.warehouse_id,
    warehouse_ids = EXCLUDED.warehouse_ids,
    allowed_functions = EXCLUDED.allowed_functions,
    must_change_password = FALSE;

DELETE FROM user_page_permissions
WHERE user_id = (SELECT user_id FROM users WHERE username = 'r2_approver');
INSERT INTO user_page_permissions (user_id, page_key)
SELECT user_id, page_key
FROM users
CROSS JOIN (VALUES ('count-approvals'), ('adjustments'), ('inventory')) AS grants(page_key)
WHERE username = 'r2_approver';

-- F1.4-C Sales Orders authorization fixtures.
-- All accounts use the lab-only password "admin" in the isolated R2 E2E DB.
-- so-full-edit is an override key stored in the same page-permission table;
-- it must never grant route access without the sales-orders page key.
INSERT INTO users (
    username, password_hash, full_name, role, warehouse_id,
    warehouse_ids, allowed_functions, is_active, must_change_password, external_id
)
VALUES
    ('r2_so_override_only', crypt('admin', gen_salt('bf')), 'F1.4 SO Override Without Page', 'USER',
     (SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E'),
     ARRAY[(SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E')], '{}', TRUE, FALSE, gen_random_uuid()),
    ('r2_so_page_only', crypt('admin', gen_salt('bf')), 'F1.4 SO Page Only', 'USER',
     (SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E'),
     ARRAY[(SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E')], '{}', TRUE, FALSE, gen_random_uuid()),
    ('r2_so_full_edit', crypt('admin', gen_salt('bf')), 'F1.4 SO Full Edit', 'USER',
     (SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E'),
     ARRAY[(SELECT warehouse_id FROM warehouses WHERE warehouse_code = 'WH-R2-E2E')], '{}', TRUE, FALSE, gen_random_uuid())
ON CONFLICT (username) DO UPDATE SET
    password_hash = EXCLUDED.password_hash,
    full_name = EXCLUDED.full_name,
    role = 'USER',
    warehouse_id = EXCLUDED.warehouse_id,
    warehouse_ids = EXCLUDED.warehouse_ids,
    allowed_functions = '{}',
    is_active = TRUE,
    must_change_password = FALSE;

DELETE FROM user_page_permissions
WHERE user_id IN (
    SELECT user_id FROM users
    WHERE username IN ('r2_so_override_only', 'r2_so_page_only', 'r2_so_full_edit')
);

INSERT INTO user_page_permissions (user_id, page_key)
SELECT user_id, 'so-full-edit'
FROM users WHERE username = 'r2_so_override_only';

INSERT INTO user_page_permissions (user_id, page_key)
SELECT user_id, 'sales-orders'
FROM users WHERE username = 'r2_so_page_only';

INSERT INTO user_page_permissions (user_id, page_key)
SELECT user_id, page_key
FROM users
CROSS JOIN (VALUES ('sales-orders'), ('so-full-edit'), ('inventory')) AS grants(page_key)
WHERE username = 'r2_so_full_edit';
