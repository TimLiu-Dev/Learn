create table products (
    sku         text primary key,
    name        text   not null,
    price_cents bigint not null check (price_cents > 0),
    stock       int    not null check (stock >= 0),
    version     bigint not null default 0
);

create table orders (
    id              uuid primary key,
    customer_id     text        not null,
    idempotency_key text        not null,
    status          text        not null check (status in ('PAID', 'CANCELLED')),
    total_cents     bigint      not null check (total_cents >= 0),
    payment_id      text,
    created_at      timestamptz not null,
    unique (customer_id, idempotency_key)
);

create index orders_newest_first on orders (created_at desc);

create table order_lines (
    order_id         uuid   not null references orders (id),
    sku              text   not null references products (sku),
    quantity         int    not null check (quantity > 0),
    unit_price_cents bigint not null
);

create index order_lines_by_order on order_lines (order_id);
