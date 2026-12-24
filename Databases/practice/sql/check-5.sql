SELECT CASE WHEN (SELECT attnotnull FROM pg_attribute WHERE attrelid = 'orders'::regclass AND attname = 'channel') THEN 'PASS' ELSE 'FAIL' END, 'orders.channel exists and is NOT NULL';
SELECT CASE WHEN EXISTS (SELECT 1 FROM pg_index WHERE indrelid = 'orders'::regclass AND indisvalid AND pg_get_indexdef(indexrelid) LIKE '%(total_cents)%') THEN 'PASS' ELSE 'FAIL' END, 'A valid index on total_cents exists';
SELECT CASE WHEN NOT EXISTS (SELECT 1 FROM pg_index WHERE NOT indisvalid) THEN 'PASS' ELSE 'FAIL' END, 'No broken index was left behind';
SELECT CASE WHEN NOT EXISTS (SELECT 1 FROM orders WHERE note IS NULL) THEN 'PASS' ELSE 'FAIL' END, 'Every note is filled in';
SELECT CASE WHEN EXISTS (SELECT 1 FROM pg_constraint c JOIN pg_attribute a ON a.attrelid = c.conrelid AND a.attnum = ANY (c.conkey) WHERE c.conrelid = 'orders'::regclass AND c.contype = 'n' AND c.convalidated AND a.attname = 'note') THEN 'PASS' ELSE 'FAIL' END, 'orders.note is NOT NULL, and validated';
