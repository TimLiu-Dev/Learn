/**
 * Live updates with Server-Sent Events, and no lost message when the browser reconnects.
 *
 * createFeed({ maxHistory })
 * - publish(data)       gives the message the next id (1, 2, 3...), sends it to every subscriber, returns the id
 * - subscriberCount()   how many clients are connected right now
 * - Keeps only the last `maxHistory` messages. The rest of the interface is yours to design.
 *
 * buildApp(feed, { heartbeatMs }), a Fastify app with GET /events:
 * - 200, content-type text/event-stream, cache-control no-cache. The headers must arrive before the first message.
 * - Each message is `id: 7\ndata: {"some":"json"}\n\n`. `data` is the published value as JSON.
 * - EventSource sends the last id it saw in a `Last-Event-ID` header when it reconnects. Send every message after
 *   that id first, then continue live, without a gap or a repeat.
 * - If some of the missed messages have already left the history, send `event: reset\ndata: {}\n\n` first, so the
 *   page knows it must reload its data, then everything you still have.
 * - No header, or a header that is not a whole number: live messages only.
 * - Send a comment line (`: ping\n\n`) every heartbeatMs, so that proxies do not close a quiet connection.
 * - When the client goes away, unsubscribe and stop the timer. A leak here is a slow crash in production.
 */
import type { FastifyInstance } from "fastify";

export interface Feed {
  publish(data: unknown): number;
  subscriberCount(): number;
}

export function createFeed(options: { maxHistory: number }): Feed {
  throw new Error("TODO: exercise 7");
}

export function buildApp(feed: Feed, options: { heartbeatMs: number }): FastifyInstance {
  throw new Error("TODO: exercise 7");
}
