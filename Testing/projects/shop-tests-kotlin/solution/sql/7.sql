select p.sku, coalesce(sum(paid.quantity), 0) as sold
from products p
left join (
  select l.sku, l.quantity from order_lines l join orders o on o.id = l.order_id and o.status = 'PAID'
) paid on paid.sku = p.sku
group by p.sku
order by p.sku;
