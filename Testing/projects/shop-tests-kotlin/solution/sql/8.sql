select customer_id, id from (
  select customer_id, id, row_number() over (partition by customer_id order by created_at desc) as place from orders
) ranked
where place = 1
order by customer_id;
