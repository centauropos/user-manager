-- Permisos PAYMENT_SETUP_VIEW / PAYMENT_SETUP_MANAGE (bancos, billeteras y lectores de tarjeta)
-- y backfill de los roles ADMIN y SUPERVISOR existentes de todos los tenants.
--
-- Se aplica A MANO (no hay Flyway en user-manager ni en auth-service). Es idempotente:
-- se puede ejecutar varias veces sin duplicar filas ni pisar asignaciones existentes.
--
-- Mismo modelo y convención que auth-service/src/main/resources/db/manual/
-- V20261010__permisos_catalogo_y_backfill_roles.sql (misma base de datos).
-- Tablas: permissions(code, description), roles(id, tenant_id, name),
--         role_permissions(role_id, permission_code).
-- Los nombres de rol se comparan sin distinguir mayúsculas (mismo criterio que el bypass de ADMIN).
--
-- Nota: user-manager también inserta los dos códigos en `permissions` al arrancar
-- (PermissionService.CATALOG, solo los que faltan), así que el orden entre este script y el
-- despliegue no importa. Lo que NO hace el arranque es asignarlos a los roles existentes:
-- de eso se ocupa este script. Los tenants nuevos reciben los permisos al sembrar sus roles.
--
-- CAJERO no recibe estos permisos: la lectura del catálogo para cerrar caja se resuelve en
-- pos-manager con CASH_SESSIONS_MANAGE. Los roles personalizados tampoco: se asignan desde la UI.

BEGIN;

-- 1) Permisos nuevos del catálogo.
INSERT INTO permissions (code, description)
SELECT v.code, v.description
FROM (VALUES
    ('PAYMENT_SETUP_VIEW',   'Ver bancos, billeteras y lectores de tarjeta'),
    ('PAYMENT_SETUP_MANAGE', 'Gestionar bancos, billeteras y lectores de tarjeta')
) AS v(code, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

-- 2) ADMIN y SUPERVISOR de cada tenant: ambos permisos.
INSERT INTO role_permissions (role_id, permission_code)
SELECT r.id, v.code
FROM roles r
CROSS JOIN (VALUES
    ('PAYMENT_SETUP_VIEW'),
    ('PAYMENT_SETUP_MANAGE')
) AS v(code)
WHERE UPPER(r.name) IN ('ADMIN', 'SUPERVISOR')
  AND EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code)
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_code = v.code
  );

COMMIT;
