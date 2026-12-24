CREATE EXTENSION IF NOT EXISTS pg_stat_statements;
SELECT setseed(0.42);

CREATE TABLE customers (
  id      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name    text NOT NULL,
  country text NOT NULL
);
INSERT INTO customers (name, country)
SELECT 'Customer ' || g, (ARRAY['TW','US','IN','DE','BR'])[1 + g % 5]
FROM generate_series(1, 50000) g;

CREATE TABLE orders (
  id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  customer_id bigint NOT NULL REFERENCES customers (id),
  status      text NOT NULL,
  total_cents bigint NOT NULL,
  note        text,
  created_at  timestamptz NOT NULL
);
INSERT INTO orders (customer_id, status, total_cents, note, created_at)
SELECT 1 + floor(random() * 50000)::bigint,
       CASE WHEN g % 100 = 0 THEN 'pending' WHEN g % 20 = 1 THEN 'cancelled' ELSE 'paid' END,
       100 + floor(random() * 50000)::bigint,
       CASE WHEN g % 10 <> 0 THEN 'order ' || g END,
       timestamptz '2026-01-01 00:00+00' + g * interval '30 seconds'
FROM generate_series(1, 1000000) g;

VACUUM ANALYZE;
