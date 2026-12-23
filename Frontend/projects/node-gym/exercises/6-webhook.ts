/**
 * Receive webhooks from a payment provider: POST /webhooks/payments. Tables: accounts and webhook_events in schema.ts.
 *
 * The request has a header `x-signature: t=<unix seconds>,v1=<hex>`, where hex is
 * HMAC-SHA256(secret, `${t}.${rawBody}`). Stripe uses the same idea.
 *
 * - Sign the raw bytes you received. JSON.stringify(req.body) can differ in spaces and key order.
 * - 401 when the header is missing or malformed, the signature is wrong, or `t` is more than 300 seconds away
 *   from now() in either direction (this stops someone replaying a captured request later).
 *   Compare with timingSafeEqual, and remember that it throws when the lengths differ.
 * - 400 when the signature is right but the body is not JSON or has no string `id` and `type`.
 * - `payment.succeeded` has data: { accountId: string, amount: positive integer } (otherwise 400).
 *   Add the amount to that account's balance.
 * - Any other type: record it, do nothing else, answer 200. Providers add new event types without asking you.
 *
 * Providers deliver at least once. The same event `id` can arrive twice, even at the same moment:
 * - A duplicate answers 200 and changes nothing.
 * - If processing fails (for example the account does not exist yet), answer 5xx and forget the event,
 *   so that the provider's retry can still succeed. Hint: one transaction for both writes.
 *
 * now() returns milliseconds, like Date.now.
 */
import type { FastifyInstance } from "fastify";
import type { Db } from "../db.ts";

export function buildApp(deps: { db: Db; secret: string; now: () => number }): FastifyInstance {
  throw new Error("TODO: exercise 6");
}
