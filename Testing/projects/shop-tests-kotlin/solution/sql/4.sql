select customer_id, idempotency_key, count(*) as orders from orders group by customer_id, idempotency_key having count(*) > 1;
