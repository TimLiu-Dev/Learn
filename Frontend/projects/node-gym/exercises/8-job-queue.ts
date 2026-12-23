/**
 * A job queue in PostgreSQL, so that a job and the data it belongs to can be saved in one transaction.
 * Table: jobs in schema.ts. Many workers, on many servers, call claim() at the same time.
 *
 * createQueue(db, { now, maxAttempts, backoffMs, leaseMs })   now() returns a Date
 *
 * enqueue(payload)   adds a job that may run immediately, returns its id
 * claim()            takes one job, or returns undefined
 * - Candidates: `queued` jobs with runAt <= now, and `running` jobs whose lease ran out (lockedUntil <= now),
 *   because their worker crashed. Lowest runAt first, then lowest id.
 * - Sets status `running`, adds 1 to attempts, sets lockedUntil to now + leaseMs.
 * - Choose the job with FOR UPDATE SKIP LOCKED, so workers never wait for each other or take the same job.
 *   Do it in one statement: update jobs ... where id = (select id ... limit 1 for update skip locked) returning ...
 * - A crashed job that already used all its attempts becomes `failed` instead of being handed out again.
 * complete(job)      status `done`
 * fail(job, error)   saves the message in lastError. Retry at now + backoffMs * 2 ** (attempts - 1): 1x, 2x, 4x...
 *                    After maxAttempts attempts the status is `failed` and it never runs again.
 * - complete and fail return true, or false (and change nothing) when this worker no longer owns the job: its lease
 *   ran out and another worker claimed it. `attempts` tells the two claims apart.
 *
 * What the tests can prove: PGlite has one connection, so two claims never really overlap and SKIP LOCKED has
 * nothing to skip. The tests check the results, and that your SQL asks for it. To see it work, open two `psql`
 * windows on a real server, run `begin; select ... for update skip locked limit 1;` in both, and compare the ids.
 */
import type { Db } from "../db.ts";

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

export function createQueue(db: Db, options: QueueOptions) {
  return {
    async enqueue(payload: unknown): Promise<number> {
      throw new Error("TODO: exercise 8");
    },
    async claim(): Promise<ClaimedJob | undefined> {
      throw new Error("TODO: exercise 8");
    },
    async complete(job: ClaimedJob): Promise<boolean> {
      throw new Error("TODO: exercise 8");
    },
    async fail(job: ClaimedJob, error: Error): Promise<boolean> {
      throw new Error("TODO: exercise 8");
    },
  };
}
