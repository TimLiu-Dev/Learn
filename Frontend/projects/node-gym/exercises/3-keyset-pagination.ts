/**
 * A repository on real PostgreSQL with Drizzle. The `tasks` table is in schema.ts.
 *
 * create(title)            inserts a task and returns the whole row (id and createdAt come from the database).
 * list({ limit, cursor })  returns one page: { items, nextCursor }
 * - Newest first: createdAt descending, then id descending when two tasks share the same createdAt.
 * - `cursor` is the nextCursor of the previous page. Leave it out for the first page.
 * - nextCursor is null when nothing is left, also when the last page is exactly full.
 * - The cursor is one opaque string that is safe in a URL without escaping.
 * - A cursor that you did not produce throws InvalidCursorError. It comes from the client, so do not trust it.
 * - No OFFSET. A task inserted while the user is on page 1 must not repeat or hide rows on page 2.
 * - createdAt is a string because Postgres stores microseconds. Going through `new Date()` loses rows.
 *
 * SQL idea: where (created_at, id) < ($1, $2). Drizzle has no helper for this, so use the `sql` tag.
 */
import type { Db } from "../db.ts";
import type { tasks } from "../schema.ts";

export type Task = typeof tasks.$inferSelect;

export class InvalidCursorError extends Error {}

export function createTaskRepository(db: Db) {
  return {
    async create(title: string): Promise<Task> {
      throw new Error("TODO: exercise 3");
    },
    async list(page: { limit: number; cursor?: string }): Promise<{ items: Task[]; nextCursor: string | null }> {
      throw new Error("TODO: exercise 3");
    },
  };
}
