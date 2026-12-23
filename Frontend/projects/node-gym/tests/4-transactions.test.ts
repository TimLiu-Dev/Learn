import { eq, sql } from "drizzle-orm";
import { AccountNotFoundError, InsufficientFundsError, saveDoc, transfer, VersionConflictError } from "#gym/4-transactions";
import { createDb } from "../db.ts";
import { accounts, docs, transfers } from "../schema.ts";

const { db, queries, reset, close } = await createDb();
// Two rules that make one of your writes fail late, as a full disk or a lost connection would.
await db.execute(sql`alter table transfers add constraint no_13 check (amount <> 13)`);
await db.execute(sql`alter table accounts add constraint ben_max check (id <> 'ben' or balance <= 150)`);
afterAll(close);
beforeEach(async () => {
  await reset();
  await db.insert(accounts).values([{ id: "ana", balance: 100 }, { id: "ben", balance: 50 }]);
  await db.insert(docs).values({ id: "d1", body: "first" });
  queries.length = 0;
});

const balances = async () => Object.fromEntries((await db.select().from(accounts)).map((a) => [a.id, a.balance]));
const untouched = async () => {
  expect(await balances()).toEqual({ ana: 100, ben: 50 });
  expect(await db.select().from(transfers)).toEqual([]);
};

test("moves money and records it", async () => {
  await transfer(db, { fromId: "ana", toId: "ben", amount: 100 });
  expect(await balances()).toEqual({ ana: 0, ben: 150 });
  expect(await db.select().from(transfers)).toMatchObject([{ fromId: "ana", toId: "ben", amount: 100 }]);
});

test("insufficient funds changes nothing", async () => {
  await expect(transfer(db, { fromId: "ana", toId: "ben", amount: 101 })).rejects.toBeInstanceOf(InsufficientFundsError);
  await untouched();
});

test("an unknown account rolls everything back", async () => {
  await expect(transfer(db, { fromId: "ana", toId: "nobody", amount: 10 })).rejects.toBeInstanceOf(AccountNotFoundError);
  await expect(transfer(db, { fromId: "nobody", toId: "ben", amount: 10 })).rejects.toBeInstanceOf(AccountNotFoundError);
  await untouched();
});

test("a write that fails halfway rolls back the earlier ones", async () => {
  await expect(transfer(db, { fromId: "ana", toId: "ben", amount: 13 })).rejects.toThrow();
  await untouched();
  await db.update(accounts).set({ balance: 1000 }).where(eq(accounts.id, "ana"));
  await expect(transfer(db, { fromId: "ana", toId: "ben", amount: 500 })).rejects.toThrow();
  expect(await balances()).toEqual({ ana: 1000, ben: 50 });
  expect(await db.select().from(transfers)).toEqual([]);
});

test.each([0, -5, 1.5])("amount %s is rejected before any query", async (amount) => {
  await expect(transfer(db, { fromId: "ana", toId: "ben", amount })).rejects.toBeInstanceOf(RangeError);
  expect(queries).toEqual([]);
});

test("transfers started together never overdraw", async () => {
  const results = await Promise.allSettled(
    Array.from({ length: 15 }, () => transfer(db, { fromId: "ana", toId: "ben", amount: 10 })),
  );
  expect(results.filter((r) => r.status === "fulfilled")).toHaveLength(10);
  expect(await balances()).toEqual({ ana: 0, ben: 150 });
  expect(await db.select().from(transfers)).toHaveLength(10);
});

test("the balance is locked or changed in place", async () => {
  await transfer(db, { fromId: "ana", toId: "ben", amount: 10 });
  expect(queries.join("\n")).toMatch(/for (no key )?update|"balance" = [^,]*"balance" [-+]/i);
});

test("saveDoc bumps the version", async () => {
  expect(await saveDoc(db, { id: "d1", version: 1, body: "second" })).toBe(2);
  expect(await saveDoc(db, { id: "d1", version: 2, body: "third" })).toBe(3);
  expect(await db.select().from(docs)).toEqual([{ id: "d1", body: "third", version: 3 }]);
});

test("of two people editing version 1, the second is told", async () => {
  const results = await Promise.allSettled([
    saveDoc(db, { id: "d1", version: 1, body: "from Ana" }),
    saveDoc(db, { id: "d1", version: 1, body: "from Ben" }),
  ]);
  const lost = results.filter((r) => r.status === "rejected");
  expect(lost).toHaveLength(1);
  expect(lost[0]!.reason).toBeInstanceOf(VersionConflictError);
  const winner = results[0].status === "fulfilled" ? "from Ana" : "from Ben";
  expect(await db.select().from(docs)).toEqual([{ id: "d1", body: winner, version: 2 }]);
});
