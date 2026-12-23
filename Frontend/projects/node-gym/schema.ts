// The tables for exercises 3 to 8. Given: you do not need to change this file.
import { sql } from "drizzle-orm";
import { index, integer, jsonb, pgTable, text, timestamp, uuid } from "drizzle-orm/pg-core";

const id = () => uuid().primaryKey().default(sql`gen_random_uuid()`);

// Exercise 3. createdAt is a string on purpose: Postgres keeps microseconds, a JS Date only milliseconds.
export const tasks = pgTable(
  "tasks",
  {
    id: id(),
    title: text().notNull(),
    createdAt: timestamp("created_at", { withTimezone: true, mode: "string" }).notNull().defaultNow(),
  },
  (t) => [index("tasks_page_idx").on(t.createdAt.desc(), t.id.desc())],
);

// Exercises 4 and 6
export const accounts = pgTable("accounts", {
  id: text().primaryKey(),
  balance: integer().notNull(),
});
export const transfers = pgTable("transfers", {
  id: id(),
  fromId: text("from_id").notNull(),
  toId: text("to_id").notNull(),
  amount: integer().notNull(),
});
export const docs = pgTable("docs", {
  id: text().primaryKey(),
  body: text().notNull(),
  version: integer().notNull().default(1),
});

// Exercise 5
export const users = pgTable("users", {
  id: id(),
  tenantId: text("tenant_id").notNull(),
  email: text().notNull().unique(),
  passwordHash: text("password_hash").notNull(),
});
export const sessions = pgTable("sessions", {
  tokenHash: text("token_hash").primaryKey(),
  userId: uuid("user_id").notNull().references(() => users.id, { onDelete: "cascade" }),
  expiresAt: timestamp("expires_at", { withTimezone: true }).notNull(),
});
export const projects = pgTable("projects", {
  id: id(),
  tenantId: text("tenant_id").notNull(),
  name: text().notNull(),
});

// Exercise 6
export const webhookEvents = pgTable("webhook_events", {
  id: text().primaryKey(),
  type: text().notNull(),
});

// Exercise 8
export const jobs = pgTable("jobs", {
  id: integer().primaryKey().generatedAlwaysAsIdentity(),
  payload: jsonb().$type<unknown>().notNull(),
  status: text({ enum: ["queued", "running", "done", "failed"] }).notNull().default("queued"),
  attempts: integer().notNull().default(0),
  runAt: timestamp("run_at", { withTimezone: true }).notNull(),
  lockedUntil: timestamp("locked_until", { withTimezone: true }),
  lastError: text("last_error"),
});
