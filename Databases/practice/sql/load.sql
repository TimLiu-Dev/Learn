\set id random(1, 1000000)
SELECT total_cents FROM orders WHERE id = :id;
UPDATE orders SET status = 'paid' WHERE id = :id;
