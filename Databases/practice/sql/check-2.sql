CREATE FUNCTION pg_temp.plan(q text) RETURNS text LANGUAGE plpgsql AS $$
DECLARE p json;
BEGIN
  EXECUTE 'EXPLAIN (FORMAT JSON) ' || q INTO p;
  RETURN p::text;
END;
$$;
SELECT CASE WHEN pg_temp.plan('SELECT * FROM orders WHERE customer_id = 4242 ORDER BY created_at DESC LIMIT 10') !~ 'Seq Scan|"Sort"' THEN 'PASS' ELSE 'FAIL' END, 'Query 1 uses an index, and needs no sort';
SELECT CASE WHEN pg_temp.plan('SELECT id, created_at FROM orders WHERE status = ''pending'' ORDER BY created_at LIMIT 50') !~ 'Seq Scan|"Sort"' THEN 'PASS' ELSE 'FAIL' END, 'Query 2 uses an index, and needs no sort';
SELECT CASE WHEN EXISTS (SELECT 1 FROM pg_index WHERE indrelid = 'orders'::regclass AND indpred IS NOT NULL AND indisvalid) THEN 'PASS' ELSE 'FAIL' END, 'Query 2 has a partial index';
SELECT CASE WHEN pg_temp.plan('SELECT count(*), sum(total_cents) FROM orders WHERE created_at >= ''2026-06-15 00:00+00'' AND created_at < ''2026-06-16 00:00+00''') !~ 'Seq Scan' THEN 'PASS' ELSE 'FAIL' END, 'Query 3, rewritten as a range, uses an index';
