-- Milestones E1 and E2: the database itself refuses to cross tenants.
-- The server sets app.tenant_id per transaction (services/db.py). With no tenant set, no row is visible.

-- TODO E1 - for all seven tables: ENABLE and FORCE row-level security, and add a policy that
-- ... only allows rows whose tenant_id equals current_setting('app.tenant_id', true).

-- TODO E2 - aegis_readonly may only SELECT, and only from orders. Then take set_config away from
-- ... everybody except the login that runs this file: inside a SELECT it could change the tenant or the role.
