-- Permisos de órdenes de pago y retenciones + backfill ADMIN/SUPERVISOR.
-- Se aplica A MANO (no hay Flyway). Idempotente.
--
-- Mismo modelo que V20261207__payment_setup_permisos.sql.

BEGIN;

INSERT INTO permissions (code, description)
SELECT v.code, v.description
FROM (VALUES
    ('PAYMENT_ORDERS_VIEW',               'Consultar órdenes de pago'),
    ('PAYMENT_ORDERS_DRAFT',              'Crear/editar borradores de órdenes de pago'),
    ('PAYMENT_ORDERS_ISSUE',              'Emitir órdenes de pago'),
    ('PAYMENT_ORDERS_CONFIRM',            'Confirmar pagos de órdenes'),
    ('PAYMENT_ORDERS_VOID',               'Anular órdenes de pago'),
    ('PAYMENT_ORDERS_WITHHOLDING_ADJUST', 'Ajustar retenciones manualmente'),
    ('RETENTION_CONFIG_MANAGE',           'Configurar regímenes de retención'),
    ('RETENTION_VIEW',                    'Consultar retenciones practicadas')
) AS v(code, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

INSERT INTO role_permissions (role_id, permission_code)
SELECT r.id, v.code
FROM roles r
CROSS JOIN (VALUES
    ('PAYMENT_ORDERS_VIEW'),
    ('PAYMENT_ORDERS_DRAFT'),
    ('PAYMENT_ORDERS_ISSUE'),
    ('PAYMENT_ORDERS_CONFIRM'),
    ('PAYMENT_ORDERS_VOID'),
    ('PAYMENT_ORDERS_WITHHOLDING_ADJUST'),
    ('RETENTION_CONFIG_MANAGE'),
    ('RETENTION_VIEW')
) AS v(code)
WHERE UPPER(r.name) IN ('ADMIN', 'SUPERVISOR')
  AND EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code)
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_code = v.code
  );

COMMIT;
