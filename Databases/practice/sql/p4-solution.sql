\set a random(1, 10)
-- always a different account: 1 to 9 steps further on, wrapping around after 10
\set b 1 + (:a + random(0, 8)) % 10
\set amount random(1, 3000)
BEGIN;
-- Lock both rows first, always in id order, so two transfers can never wait for each other
SELECT id FROM p4_accounts WHERE id IN (:a, :b) ORDER BY id FOR UPDATE;
-- Credit only if the debit really happened
WITH debit AS (
  UPDATE p4_accounts SET balance = balance - :amount
  WHERE id = :a AND balance >= :amount
  RETURNING id
)
UPDATE p4_accounts SET balance = balance + :amount
WHERE id = :b AND EXISTS (SELECT 1 FROM debit);
COMMIT;
