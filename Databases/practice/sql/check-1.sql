SELECT CASE WHEN (SELECT count(*) FROM countries) = 5 THEN 'PASS' ELSE 'FAIL' END, 'countries holds the 5 rows from the CSV file';
SELECT CASE WHEN has_table_privilege('p1_reader', 'customers', 'SELECT') THEN 'PASS' ELSE 'FAIL' END, 'p1_reader can read customers';
SELECT CASE WHEN NOT has_table_privilege('p1_reader', 'orders', 'SELECT') AND NOT has_table_privilege('p1_reader', 'customers', 'INSERT, UPDATE, DELETE') THEN 'PASS' ELSE 'FAIL' END, 'p1_reader can do nothing else';
SELECT CASE WHEN (SELECT rolcanlogin AND NOT rolsuper FROM pg_roles WHERE rolname = 'p1_reader') THEN 'PASS' ELSE 'FAIL' END, 'p1_reader can log in and is not a superuser';
