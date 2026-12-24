SELECT CASE WHEN NOT pg_is_in_recovery() THEN 'PASS' ELSE 'FAIL' END, 'The restored server is open for writes';
SELECT CASE WHEN (SELECT count(*) FROM p6_payments) = 1500 THEN 'PASS' ELSE 'FAIL' END, 'All 1,500 payments are back, including the 500 made after the base backup';
