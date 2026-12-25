-- Milestones E1 and E2: the database itself refuses to cross tenants.
-- The server sets app.tenant_id per transaction (services/db.py). With no tenant set, no row is visible.

-- >>> your part: E1 - for all seven tables: ENABLE and FORCE row-level security, and add a policy that
-- ... only allows rows whose tenant_id equals current_setting('app.tenant_id', true).
DO $$
DECLARE
    t TEXT;
BEGIN
    FOREACH t IN ARRAY ARRAY['orders', 'dlq_events', 'sync_state', 'doc_chunks', 'directory_users', 'approvals', 'refunds']
    LOOP
        EXECUTE format('ALTER TABLE %I ENABLE ROW LEVEL SECURITY', t);
        EXECUTE format('ALTER TABLE %I FORCE ROW LEVEL SECURITY', t);
        EXECUTE format(
            'CREATE POLICY tenant_only ON %I USING (tenant_id = current_setting(''app.tenant_id'', true))', t
        );
    END LOOP;
END $$;
-- <<< end

-- >>> your part: E2 - aegis_readonly may only SELECT, and only from orders. Then take set_config away from
-- ... everybody except the login that runs this file: inside a SELECT it could change the tenant or the role.
GRANT SELECT ON orders TO aegis_readonly;
-- Needs a superuser. Where a cloud provider does not allow it, use one login per tenant for reports instead.
REVOKE EXECUTE ON FUNCTION set_config(text, text, boolean) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION set_config(text, text, boolean) TO CURRENT_USER;
-- <<< end
