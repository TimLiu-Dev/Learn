import { createHmac, timingSafeEqual } from "node:crypto";
import { eq, sql } from "drizzle-orm";
import Fastify, { type FastifyInstance } from "fastify";
import { z } from "zod";
import type { Db } from "../db.ts";
import { accounts, webhookEvents } from "../schema.ts";

const TOLERANCE_SECONDS = 300;

const Event = z.object({ id: z.string().min(1), type: z.string().min(1), data: z.unknown().optional() });
const Payment = z.object({ accountId: z.string(), amount: z.number().int().positive() });

function isAuthentic(header: unknown, rawBody: Buffer, secret: string, nowMs: number): boolean {
  const match = typeof header === "string" && /^t=(\d+),v1=([0-9a-f]{64})$/.exec(header);
  if (!match) return false;
  const [, t, signature] = match;
  if (Math.abs(nowMs / 1000 - Number(t)) > TOLERANCE_SECONDS) return false;
  const expected = createHmac("sha256", secret).update(`${t}.`).update(rawBody).digest();
  return timingSafeEqual(expected, Buffer.from(signature!, "hex")); // the regex fixed the length at 32 bytes
}

function parseJson(raw: Buffer): unknown {
  try {
    return JSON.parse(raw.toString("utf8"));
  } catch {
    return undefined;
  }
}

export function buildApp({ db, secret, now }: { db: Db; secret: string; now: () => number }): FastifyInstance {
  const app = Fastify();
  // Keep the body as bytes. In a bigger app, register this inside a plugin so only the webhook routes get it.
  app.removeAllContentTypeParsers();
  app.addContentTypeParser("*", { parseAs: "buffer" }, (_req, body, done) => done(null, body));

  app.post<{ Body: Buffer | undefined }>("/webhooks/payments", async (req, reply) => {
    const raw = req.body ?? Buffer.alloc(0);
    if (!isAuthentic(req.headers["x-signature"], raw, secret, now())) return reply.code(401).send({ error: "Bad signature" });

    const event = Event.safeParse(parseJson(raw));
    if (!event.success) return reply.code(400).send({ error: "Not an event" });
    const { id, type, data } = event.data;
    const payment = type === "payment.succeeded" ? Payment.safeParse(data) : undefined;
    if (payment && !payment.success) return reply.code(400).send({ error: "Not a payment" });

    await db.transaction(async (tx) => {
      // The primary key decides who is first. A SELECT followed by an INSERT would let two through.
      const [fresh] = await tx.insert(webhookEvents).values({ id, type }).onConflictDoNothing().returning();
      if (!fresh || !payment) return;
      const [credited] = await tx
        .update(accounts)
        .set({ balance: sql`${accounts.balance} + ${payment.data.amount}` })
        .where(eq(accounts.id, payment.data.accountId))
        .returning();
      if (!credited) throw new Error(`Unknown account ${payment.data.accountId}`); // rolls back the event row too
    });
    return { received: true };
  });

  return app;
}
