import { createHmac } from "node:crypto";
import type { FastifyInstance } from "fastify";
import { buildApp } from "#gym/6-webhook";
import { createDb } from "../db.ts";
import { accounts, webhookEvents } from "../schema.ts";

const NOW = 1_800_000_000_000;
const { db, reset, close } = await createDb();
let app: FastifyInstance;
beforeEach(async () => {
  await reset();
  await db.insert(accounts).values({ id: "acc_1", balance: 0 });
  app = buildApp({ db, secret: "whsec_test", now: () => NOW });
});
afterEach(() => app?.close());
afterAll(close);

const paid = (id: string, accountId = "acc_1", amount = 500) => ({ id, type: "payment.succeeded", data: { accountId, amount } });
const sign = (body: string, t = NOW / 1000, secret = "whsec_test") =>
  `t=${t},v1=${createHmac("sha256", secret).update(`${t}.${body}`).digest("hex")}`;
const send = (body: string, signature: string | undefined = sign(body)) =>
  app.inject({
    method: "POST",
    url: "/webhooks/payments",
    headers: { "content-type": "application/json", ...(signature !== "" && { "x-signature": signature }) },
    payload: body,
  });
const balance = async (id = "acc_1") => (await db.select().from(accounts)).find((a) => a.id === id)?.balance;

test("credits the account, whatever the JSON formatting", async () => {
  expect((await send(JSON.stringify(paid("evt_1")))).statusCode).toBe(200);
  expect((await send(JSON.stringify(paid("evt_2"), null, 2))).statusCode).toBe(200);
  expect(await balance()).toBe(1000);
});

test("rejects missing, malformed and wrong signatures with 401", async () => {
  const body = JSON.stringify(paid("evt_1"));
  const bad = ["", "nonsense", `t=${NOW / 1000}`, `t=${NOW / 1000},v1=abc`, sign(body, NOW / 1000, "other"), sign(`${body} `)];
  for (const signature of bad) expect((await send(body, signature)).statusCode, signature).toBe(401);
  // The timestamp is part of what is signed, so it cannot be refreshed.
  expect((await send(body, sign(body, NOW / 1000 - 9000).replace(/t=\d+/, `t=${NOW / 1000}`))).statusCode).toBe(401);
  expect(await balance()).toBe(0);
});

test("accepts 300 seconds of difference, not more", async () => {
  const t = NOW / 1000;
  const status = async (id: string, time: number) => {
    const body = JSON.stringify(paid(id));
    return (await send(body, sign(body, time))).statusCode;
  };
  expect(await status("old", t - 300)).toBe(200);
  expect(await status("ahead", t + 300)).toBe(200);
  expect(await status("too-old", t - 301)).toBe(401);
  expect(await status("too-far-ahead", t + 301)).toBe(401);
});

test("signed nonsense is a 400", async () => {
  for (const body of ["{oops", "null", "{}", '{"id":"evt_1"}', JSON.stringify(paid("evt_1", "acc_1", -5))]) {
    expect((await send(body)).statusCode, body).toBe(400);
  }
  expect(await db.select().from(webhookEvents)).toEqual([]);
});

test("a duplicate is acknowledged but counted once", async () => {
  const body = JSON.stringify(paid("evt_1"));
  const results = await Promise.all([send(body), send(body), send(body)]);
  expect(results.map((r) => r.statusCode)).toEqual([200, 200, 200]);
  expect((await send(body)).statusCode).toBe(200);
  expect(await balance()).toBe(500);
});

test("unknown event types are recorded and ignored", async () => {
  expect((await send(JSON.stringify({ id: "evt_9", type: "invoice.updated" }))).statusCode).toBe(200);
  expect(await db.select().from(webhookEvents)).toEqual([{ id: "evt_9", type: "invoice.updated" }]);
  expect(await balance()).toBe(0);
});

test("a failed event can be delivered again", async () => {
  const body = JSON.stringify(paid("evt_1", "acc_late"));
  expect((await send(body)).statusCode).toBeGreaterThanOrEqual(500);
  expect(await db.select().from(webhookEvents)).toEqual([]);
  await db.insert(accounts).values({ id: "acc_late", balance: 0 });
  expect((await send(body)).statusCode).toBe(200);
  expect(await balance("acc_late")).toBe(500);
});
