import { createQueue } from "#gym/8-job-queue";
import { createDb } from "../db.ts";
import { jobs } from "../schema.ts";

const { db, queries, reset, close } = await createDb();
let time: number;
beforeEach(async () => {
  await reset();
  time = Date.UTC(2027, 0, 1);
});
afterAll(close);

const queue = createQueue(db, { now: () => new Date(time), maxAttempts: 3, backoffMs: 1000, leaseMs: 30_000 });
const row = async (id: number) => (await db.select().from(jobs)).find((j) => j.id === id)!;

test("claims in order, completes, and then the queue is empty", async () => {
  const first = await queue.enqueue({ email: "a@x.test" });
  time += 1;
  const second = await queue.enqueue({ email: "b@x.test" });
  const a = (await queue.claim())!;
  expect(a).toEqual({ id: first, payload: { email: "a@x.test" }, attempts: 1 });
  expect(await row(first)).toMatchObject({ status: "running", attempts: 1, lockedUntil: new Date(time + 30_000) });
  expect((await queue.claim())!.id).toBe(second);
  expect(await queue.claim()).toBeUndefined();
  expect(await queue.complete(a)).toBe(true);
  expect((await row(first)).status).toBe("done");
});

test("claims started together get different jobs", async () => {
  for (let i = 0; i < 10; i++) await queue.enqueue(i);
  const claimed = await Promise.all(Array.from({ length: 12 }, () => queue.claim()));
  const ids = claimed.filter((j) => j !== undefined).map((j) => j.id);
  expect(ids).toHaveLength(10);
  expect(new Set(ids).size).toBe(10);
});

test("the claim uses FOR UPDATE SKIP LOCKED inside the UPDATE", async () => {
  await queue.enqueue("x");
  queries.length = 0;
  await queue.claim();
  expect(queries.join("\n")).toMatch(/update\s+"?jobs"?[\s\S]*for update skip locked/i);
});

test("a failed job waits longer each time, then stops for good", async () => {
  const id = await queue.enqueue("x");
  for (const wait of [1000, 2000]) {
    expect(await queue.fail((await queue.claim())!, new Error("SMTP down"))).toBe(true);
    expect(await row(id)).toMatchObject({ status: "queued", lastError: "SMTP down" });
    time += wait - 1;
    expect(await queue.claim()).toBeUndefined();
    time += 1;
  }
  const last = (await queue.claim())!;
  expect(last.attempts).toBe(3);
  expect(await queue.fail(last, new Error("still down"))).toBe(true);
  expect(await row(id)).toMatchObject({ status: "failed", attempts: 3, lastError: "still down" });
  time += 3_600_000;
  expect(await queue.claim()).toBeUndefined();
});

test("a job is rescued when its worker crashes", async () => {
  const id = await queue.enqueue("x");
  await queue.claim();
  time += 29_999;
  expect(await queue.claim()).toBeUndefined();
  time += 1;
  expect(await queue.claim()).toMatchObject({ id, attempts: 2 });
});

test("a slow worker cannot finish a job that someone else took over", async () => {
  const id = await queue.enqueue("x");
  const slow = (await queue.claim())!;
  time += 30_000;
  const fast = (await queue.claim())!;
  expect(await queue.complete(slow)).toBe(false);
  expect(await queue.fail(slow, new Error("late"))).toBe(false);
  expect(await row(id)).toMatchObject({ status: "running", attempts: 2, lastError: null });
  expect(await queue.complete(fast)).toBe(true);
});

test("a job that crashes its worker every time ends as failed", async () => {
  const id = await queue.enqueue("poison");
  for (let i = 0; i < 3; i++) {
    expect((await queue.claim())!.id).toBe(id);
    time += 30_000;
  }
  expect(await queue.claim()).toBeUndefined();
  expect((await row(id)).status).toBe("failed");
});
