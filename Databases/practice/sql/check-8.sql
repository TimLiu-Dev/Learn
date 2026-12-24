SELECT CASE WHEN current_setting('server_version_num')::int >= 190000 THEN 'PASS' ELSE 'FAIL' END, 'The server on port 5443 runs version 19';
SELECT CASE WHEN (SELECT count(*) FROM pgbench_accounts) = 1000000 THEN 'PASS' ELSE 'FAIL' END, 'All 1,000,000 rows survived the upgrade';
SELECT CASE WHEN EXISTS (SELECT 1 FROM pg_stats WHERE tablename = 'pgbench_accounts') THEN 'PASS' ELSE 'FAIL' END, 'Planner statistics are present';
