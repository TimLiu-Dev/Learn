SELECT CASE WHEN (SELECT sum(balance) FROM p4_accounts) = 100000 THEN 'PASS' ELSE 'FAIL' END, 'No money was created or lost';
SELECT CASE WHEN (SELECT min(balance) FROM p4_accounts) >= 0 THEN 'PASS' ELSE 'FAIL' END, 'No account went below zero';
SELECT CASE WHEN (SELECT count(*) FROM p4_accounts WHERE balance <> 10000) > 0 THEN 'PASS' ELSE 'FAIL' END, 'Money really moved';
SELECT CASE WHEN (SELECT deadlocks FROM pg_stat_database WHERE datname = current_database()) = 0 THEN 'PASS' ELSE 'FAIL' END, 'No deadlocks';
