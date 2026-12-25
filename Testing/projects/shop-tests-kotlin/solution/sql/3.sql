select o.id from orders o left join order_lines l on l.order_id = o.id where l.order_id is null;
