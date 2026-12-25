select p.name, l.quantity from order_lines l join products p on p.sku = l.sku where l.order_id = 'o-4' order by p.name;
