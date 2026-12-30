-- Permisos de notas de crédito + backfill ADMIN/SUPERVISOR/CAJERO.
-- Se aplica A MANO (no hay Flyway). Idempotente.

BEGIN;

INSERT INTO permissions (code, description)
SELECT v.code, v.description
FROM (VALUES
    ('CREDIT_NOTES_VIEW',   'Ver notas de crédito'),
    ('CREDIT_NOTES_CREATE', 'Emitir notas de crédito')
) AS v(code, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

INSERT INTO role_permissions (role_id, permission_code)
SELECT r.id, v.code
FROM roles r
CROSS JOIN (VALUES
    ('CREDIT_NOTES_VIEW'),
    ('CREDIT_NOTES_CREATE')
) AS v(code)
WHERE UPPER(r.name) IN ('ADMIN', 'SUPERVISOR', 'CAJERO')
  AND EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code)
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_code = v.code
  );

COMMIT;
