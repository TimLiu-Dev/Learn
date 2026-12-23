import { and, eq, inArray, sql } from "drizzle-orm";
import type { Db } from "../db.ts";
import { accounts, docs, transfers } from "../schema.ts";

export class InsufficientFundsError extends Error {}
export class AccountNotFoundError extends Error {}
export class VersionConflictError extends Error {}

export async function transfer(db: Db, { fromId, toId, amount }: { fromId: string; toId: string; amount: number }): Promise<void> {
  if (!Number.isInteger(amount) || amount <= 0) throw new RangeError("amount must be a positive integer");

  // Throwing inside the callback is what rolls back. Every query must use `tx`, not `db`.
  await db.transaction(async (tx) => {
    const locked = await tx
      .select()
      .from(accounts)
      .where(inArray(accounts.id, [fromId, toId]))
      .orderBy(accounts.id) // always the same order, so A->B and B->A cannot deadlock
      .for("update");
    const from = locked.find((a) => a.id === fromId);
    const to = locked.find((a) => a.id === toId);
    if (!from || !to) throw new AccountNotFoundError();
    if (from.balance < amount) throw new InsufficientFundsError();

    await tx.update(accounts).set({ balance: sql`${accounts.balance} - ${amount}` }).where(eq(accounts.id, fromId));
    await tx.update(accounts).set({ balance: sql`${accounts.balance} + ${amount}` }).where(eq(accounts.id, toId));
    await tx.insert(transfers).values({ fromId, toId, amount });
  });
}

export async function saveDoc(db: Db, { id, version, body }: { id: string; version: number; body: string }): Promise<number> {
  // Check and write in one statement: there is no gap for another request to slip into.
  const [saved] = await db
    .update(docs)
    .set({ body, version: sql`${docs.version} + 1` })
    .where(and(eq(docs.id, id), eq(docs.version, version)))
    .returning({ version: docs.version });
  if (!saved) throw new VersionConflictError();
  return saved.version;
}
