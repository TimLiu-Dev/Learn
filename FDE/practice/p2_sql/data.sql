-- The tables. Look at them before you write a query:  sqlite3 is part of Python, nothing to install.
CREATE TABLE customers (id TEXT PRIMARY KEY, name TEXT NOT NULL, country TEXT);
CREATE TABLE orders (id TEXT NOT NULL, customer_id TEXT NOT NULL, amount_cents INTEGER, status TEXT, changed_at TEXT NOT NULL);
CREATE TABLE payments (id TEXT PRIMARY KEY, order_id TEXT NOT NULL, amount_cents INTEGER NOT NULL);

INSERT INTO customers VALUES ('c1', 'Acme', 'US'), ('c2', 'Globex', NULL), ('c3', 'Initech', 'DE'), ('c4', 'Umbrella', 'DE');
-- The export contains every version of an order, so an id can appear more than once.
INSERT INTO orders VALUES
  ('o1', 'c1', 10000, 'pending', '2027-01-01'), ('o1', 'c1', 10000, 'paid',      '2027-01-03'),
  ('o2', 'c1', 5000,  'paid',    '2027-01-02'), ('o3', 'c2', NULL,  'paid',      '2027-01-05'),
  ('o4', 'c2', 7000,  'paid',    '2027-01-06'), ('o5', 'c3', 2000,  'cancelled', '2027-02-01'),
  ('o6', 'c9', 1000,  'paid',    '2027-02-02'), ('o7', 'c1', 3000,  'paid',      '2027-02-10');
INSERT INTO payments VALUES ('p1', 'o1', 6000), ('p2', 'o1', 4000), ('p3', 'o2', 4500), ('p4', 'o4', 7000);

-- The newest version of every order. Queries 3 to 8 may use it.
CREATE VIEW current_orders AS
SELECT id, customer_id, amount_cents, status, changed_at FROM (
  SELECT *, row_number() OVER (PARTITION BY id ORDER BY changed_at DESC) AS version FROM orders
) WHERE version = 1;
