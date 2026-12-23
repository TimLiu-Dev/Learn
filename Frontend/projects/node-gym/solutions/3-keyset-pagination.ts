import { desc, sql } from "drizzle-orm";
import { z } from "zod";
import type { Db } from "../db.ts";
import { tasks } from "../schema.ts";

export type Task = typeof tasks.$inferSelect;

export class InvalidCursorError extends Error {}

const Cursor = z.tuple([z.string().regex(/^\d{4}-\d\d-\d\d \d\d:\d\d:\d\d(\.\d+)?[+-]\d\d(:\d\d)?$/), z.uuid()]);

const encode = (task: Task) => Buffer.from(JSON.stringify([task.createdAt, task.id])).toString("base64url");

function decode(cursor: string) {
  try {
    return Cursor.parse(JSON.parse(Buffer.from(cursor, "base64url").toString("utf8")));
  } catch {
    throw new InvalidCursorError("Invalid cursor");
  }
}

export function createTaskRepository(db: Db) {
  return {
    async create(title: string): Promise<Task> {
      const [task] = await db.insert(tasks).values({ title }).returning();
      return task!;
    },

    async list({ limit, cursor }: { limit: number; cursor?: string }): Promise<{ items: Task[]; nextCursor: string | null }> {
      const after = cursor === undefined ? undefined : decode(cursor);
      const rows = await db
        .select()
        .from(tasks)
        // A row comparison: one index seek on (created_at, id), however deep the page is.
        .where(after && sql`(${tasks.createdAt}, ${tasks.id}) < (${after[0]}::timestamptz, ${after[1]}::uuid)`)
        .orderBy(desc(tasks.createdAt), desc(tasks.id))
        .limit(limit + 1); // one extra row answers "is there a next page?" without a COUNT
      const items = rows.slice(0, limit);
      return { items, nextCursor: rows.length > limit ? encode(items.at(-1)!) : null };
    },
  };
}
