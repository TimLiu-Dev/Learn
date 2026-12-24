-- pgbench script: move money between two random accounts. IT IS BROKEN. Fix it.
-- :a, :b and :amount are pgbench variables. \gset stores a query result in a variable,
-- just like reading a balance into Kotlin before you write it back.
\set a random(1, 10)
\set b random(1, 10)
\set amount random(1, 3000)
BEGIN;
SELECT balance AS balance_a FROM p4_accounts WHERE id = :a \gset
SELECT balance AS balance_b FROM p4_accounts WHERE id = :b \gset
UPDATE p4_accounts SET balance = :balance_a - :amount WHERE id = :a;
UPDATE p4_accounts SET balance = :balance_b + :amount WHERE id = :b;
COMMIT;
