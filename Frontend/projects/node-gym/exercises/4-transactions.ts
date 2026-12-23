/**
 * Two ways to keep data correct when requests overlap. Tables: accounts, transfers and docs in schema.ts.
 *
 * transfer(db, { fromId, toId, amount })
 * - In ONE transaction: take `amount` from one account, add it to the other, insert a row in `transfers`.
 * - Throws InsufficientFundsError or AccountNotFoundError (either account). Then nothing at all may have changed.
 *   Careful: an UPDATE that matches no row is not an error in SQL.
 * - `amount` must be a positive integer, otherwise throw RangeError before touching the database.
 * - Two transfers may run at the same time on two servers. Reading the balance in one statement and writing
 *   it in the next loses money, even inside a transaction (the default level is READ COMMITTED).
 *   Lock the rows with SELECT ... FOR UPDATE, or change the balance in place with a condition in the WHERE.
 *
 * saveDoc(db, { id, version, body })
 * - Optimistic locking: `version` is the one the user loaded. Save only if it is still the current one.
 * - Returns the new version (old + 1), or throws VersionConflictError. Nobody's text is overwritten silently.
 *
 * What the tests can prove: PGlite is real PostgreSQL but has a single connection, so transactions queue up
 * and never truly overlap. A forgotten lock would not show, so one test reads the SQL you send instead:
 * it wants FOR UPDATE, or `balance = balance - ...`. Locking in a fixed order (by id) avoids deadlocks; do it,
 * although no test here can catch it.
 */
import type { Db } from "../db.ts";

export class InsufficientFundsError extends Error {}
export class AccountNotFoundError extends Error {}
export class VersionConflictError extends Error {}

export async function transfer(db: Db, input: { fromId: string; toId: string; amount: number }): Promise<void> {
  throw new Error("TODO: exercise 4");
}

export async function saveDoc(db: Db, input: { id: string; version: number; body: string }): Promise<number> {
  throw new Error("TODO: exercise 4");
}
