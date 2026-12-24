CREATE TEMP TABLE fresh AS SELECT * FROM p3_sessions;
SELECT CASE WHEN (SELECT count(*) FROM p3_sessions) = 200000 THEN 'PASS' ELSE 'FAIL' END, 'p3_sessions still has its 200,000 rows';
SELECT CASE WHEN pg_relation_size('p3_sessions') < 1.2 * pg_relation_size('fresh') THEN 'PASS' ELSE 'FAIL' END, 'The table is as small as a fresh copy';
SELECT CASE WHEN (SELECT coalesce(reloptions::text, '') !~ 'autovacuum_enabled=(false|off)' FROM pg_class WHERE oid = 'p3_sessions'::regclass) THEN 'PASS' ELSE 'FAIL' END, 'Autovacuum is on again';
