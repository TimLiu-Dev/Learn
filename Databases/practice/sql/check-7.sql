SELECT CASE WHEN (SELECT relrowsecurity FROM pg_class WHERE oid = 'p7_notes'::regclass) THEN 'PASS' ELSE 'FAIL' END, 'Row-Level Security is on';
SELECT CASE WHEN (SELECT NOT rolsuper AND NOT rolbypassrls FROM pg_roles WHERE rolname = 'p7_app') AND (SELECT pg_get_userbyid(relowner) <> 'p7_app' FROM pg_class WHERE oid = 'p7_notes'::regclass) THEN 'PASS' ELSE 'FAIL' END, 'p7_app has no special rights and does not own the table';
SET ROLE p7_app;
SELECT CASE WHEN (SELECT count(*) FROM p7_notes) = 0 THEN 'PASS' ELSE 'FAIL' END, 'Without a tenant, nothing is visible';
SET app.tenant_id = '1';
SELECT CASE WHEN (SELECT count(*) FROM p7_notes) > 0 AND NOT EXISTS (SELECT 1 FROM p7_notes WHERE tenant_id <> 1) THEN 'PASS' ELSE 'FAIL' END, 'Tenant 1 sees only its own notes';
DO $$
BEGIN
  INSERT INTO p7_notes (tenant_id, body) VALUES (2, 'written by tenant 1');
  RAISE EXCEPTION 'tenant 1 could write a row for tenant 2';
EXCEPTION WHEN insufficient_privilege THEN
  NULL;
END;
$$;
SELECT CASE WHEN true THEN 'PASS' ELSE 'FAIL' END, 'Tenant 1 cannot write rows for tenant 2 (an ERROR above means it could)';
