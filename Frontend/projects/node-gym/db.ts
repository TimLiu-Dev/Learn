// A real PostgreSQL, compiled to WebAssembly and running inside this process. Given: do not change this file.
import { PGlite } from "@electric-sql/pglite";
import { drizzle, type PgliteDatabase } from "drizzle-orm/pglite";
import * as schema from "./schema.ts";

export type Db = PgliteDatabase<typeof schema>;

// In a real project drizzle-kit generates this SQL from schema.ts. Here it is by hand, to keep the setup small.
const DDL = `
  create table tasks (id uuid primary key default gen_random_uuid(), title text not null,
    created_at timestamptz not null default now());
  create index tasks_page_idx on tasks (created_at desc, id desc);
  create table accounts (id text primary key, balance integer not null check (balance >= 0));
  create table transfers (id uuid primary key default gen_random_uuid(),
    from_id text not null references accounts, to_id text not null references accounts,
    amount integer not null check (amount > 0));
  create table docs (id text primary key, body text not null, version integer not null default 1);
  create table users (id uuid primary key default gen_random_uuid(), tenant_id text not null,
    email text not null unique, password_hash text not null);
  create table sessions (token_hash text primary key,
    user_id uuid not null references users on delete cascade, expires_at timestamptz not null);
  create table projects (id uuid primary key default gen_random_uuid(), tenant_id text not null, name text not null);
  create table webhook_events (id text primary key, type text not null);
  create table jobs (id integer primary key generated always as identity, payload jsonb not null,
    status text not null default 'queued', attempts integer not null default 0,
    run_at timestamptz not null, locked_until timestamptz, last_error text);
`;

/** A fresh database with empty tables. `queries` collects every SQL statement Drizzle sends. */
export async function createDb() {
  const client = new PGlite();
  await client.exec(DDL);
  const queries: string[] = [];
  const db: Db = drizzle(client, { schema, logger: { logQuery: (query) => queries.push(query) } });
  const reset = async () => {
    await client.exec(
      "truncate tasks, accounts, transfers, docs, users, sessions, projects, webhook_events, jobs restart identity",
    );
    queries.length = 0;
  };
  return { db, queries, reset, close: () => client.close() };
}
