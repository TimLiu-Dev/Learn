create table accounts (
    id            text primary key,
    owner         text   not null,
    balance_cents bigint not null check (balance_cents >= 0)
);

-- Double entry: the rows of one transfer always add up to zero
create table ledger_entries (
    id          bigint generated always as identity primary key,
    transfer_id text   not null,
    account_id  text   not null references accounts (id),
    delta_cents bigint not null
);

create table idempotency_keys (
    owner        text not null,
    key          text not null,
    request_hash text not null,
    transfer_id  text,
    primary key (owner, key)
);

create table outbox (
    id        bigint generated always as identity primary key,
    event_id  text    not null unique,
    payload   text    not null,
    published boolean not null default false
);
