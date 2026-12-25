select id, total_cents from orders where customer_id = 'ana' and status = 'PAID' order by created_at desc;
