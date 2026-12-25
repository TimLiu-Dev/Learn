select p.sku from products p
where not exists (
  select 1 from order_lines l join orders o on o.id = l.order_id
  where l.sku = p.sku and o.status = 'PAID'
);
