-- The tables of PulseOrder, without its safety rules, filled by a careless import.
-- Some rows are wrong on purpose. Your queries find them.
create table products (sku text, name text, price_cents bigint, stock int);
create table orders (id text, customer_id text, idempotency_key text, status text, total_cents bigint, created_at timestamp);
create table order_lines (order_id text, sku text, quantity int, unit_price_cents bigint);

insert into products values
  ('TEA-1', 'Green tea', 450, 90), ('COFFEE-1', 'Coffee beans', 1299, 40), ('HONEY-1', 'Wild honey', 899, 12), ('MUG-1', 'Travel mug', 1850, 0);

insert into orders values
  ('o-1', 'ana', 'k-1', 'PAID',       900, '2027-01-04 09:00'),
  ('o-2', 'bo',  'k-1', 'PAID',      1299, '2027-01-04 10:00'),
  ('o-3', 'ana', 'k-2', 'CANCELLED', 1850, '2027-01-05 08:30'),
  ('o-4', 'ana', 'k-3', 'PAID',      1348, '2027-01-06 12:00'),
  ('o-5', 'bo',  'k-7', 'PAID',       899, '2027-01-06 18:15'),
  ('o-6', 'bo',  'k-7', 'PAID',       899, '2027-01-06 18:15:02'),
  ('o-7', 'cem', 'k-1', 'PAID',      2598, '2027-01-07 07:45'),
  ('o-8', 'cem', 'k-2', 'PAID',      2097, '2027-01-08 16:20');

insert into order_lines values
  ('o-1', 'TEA-1',    2,  450),
  ('o-2', 'COFFEE-1', 1, 1299),
  ('o-3', 'MUG-1',    1, 1850),
  ('o-4', 'TEA-1',    1,  450),
  ('o-4', 'HONEY-1',  1,  899),
  ('o-5', 'HONEY-1',  1,  899),
  ('o-6', 'HONEY-1',  1,  899),
  ('o-8', 'COFFEE-1', 1, 1299),
  ('o-8', 'HONEY-1',  1,  899);
