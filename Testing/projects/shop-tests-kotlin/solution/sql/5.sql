select o.id, o.total_cents, sum(l.quantity * l.unit_price_cents) as expected
from orders o
join order_lines l on l.order_id = o.id
group by o.id, o.total_cents
having o.total_cents <> sum(l.quantity * l.unit_price_cents);
