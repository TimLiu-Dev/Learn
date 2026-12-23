import { and, asc, eq, gte, lt, lte, or, sql } from "drizzle-orm";
import type { Db } from "../db.ts";
import { jobs } from "../schema.ts";

export interface ClaimedJob {
  id: number;
  payload: unknown;
  attempts: number;
}

export interface QueueOptions {
  now: () => Date;
  maxAttempts: number;
  backoffMs: number;
  leaseMs: number;
}

export function createQueue(db: Db, { now, maxAttempts, backoffMs, leaseMs }: QueueOptions) {
  const later = (ms: number) => new Date(now().getTime() + ms);
  // "Still mine": nobody claimed it after me, because a new claim adds 1 to attempts.
  const owned = (job: ClaimedJob) => and(eq(jobs.id, job.id), eq(jobs.status, "running"), eq(jobs.attempts, job.attempts));

  return {
    async enqueue(payload: unknown): Promise<number> {
      const [job] = await db.insert(jobs).values({ payload, runAt: now() }).returning({ id: jobs.id });
      return job!.id;
    },

    async claim(): Promise<ClaimedJob | undefined> {
      const leaseExpired = and(eq(jobs.status, "running"), lte(jobs.lockedUntil, now()));
      await db
        .update(jobs)
        .set({ status: "failed", lockedUntil: null, lastError: "Worker stopped responding" })
        .where(and(leaseExpired, gte(jobs.attempts, maxAttempts)));

      const next = db
        .select({ id: jobs.id })
        .from(jobs)
        .where(or(and(eq(jobs.status, "queued"), lte(jobs.runAt, now())), and(leaseExpired, lt(jobs.attempts, maxAttempts))))
        .orderBy(asc(jobs.runAt), asc(jobs.id))
        .limit(1)
        .for("update", { skipLocked: true });
      const [job] = await db
        .update(jobs)
        .set({ status: "running", attempts: sql`${jobs.attempts} + 1`, lockedUntil: later(leaseMs) })
        .where(eq(jobs.id, sql`(${next})`))
        .returning({ id: jobs.id, payload: jobs.payload, attempts: jobs.attempts });
      return job;
    },

    async complete(job: ClaimedJob): Promise<boolean> {
      const done = await db.update(jobs).set({ status: "done", lockedUntil: null }).where(owned(job)).returning({ id: jobs.id });
      return done.length === 1;
    },

    async fail(job: ClaimedJob, error: Error): Promise<boolean> {
      const outcome =
        job.attempts >= maxAttempts
          ? { status: "failed" as const }
          : { status: "queued" as const, runAt: later(backoffMs * 2 ** (job.attempts - 1)) };
      const updated = await db
        .update(jobs)
        .set({ ...outcome, lockedUntil: null, lastError: error.message })
        .where(owned(job))
        .returning({ id: jobs.id });
      return updated.length === 1;
    },
  };
}
