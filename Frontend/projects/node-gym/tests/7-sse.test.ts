import type { FastifyInstance } from "fastify";
import { buildApp, createFeed, type Feed } from "#gym/7-sse";

let feed: Feed;
let app: FastifyInstance;
let base: string;
const open: AbortController[] = [];

async function start(heartbeatMs = 60_000, maxHistory = 5) {
  feed = createFeed({ maxHistory });
  app = buildApp(feed, { heartbeatMs });
  base = await app.listen({ port: 0, host: "127.0.0.1" });
}
afterEach(async () => {
  for (const controller of open.splice(0)) controller.abort();
  await app?.close();
});

async function connect(lastEventId?: string) {
  const controller = new AbortController();
  open.push(controller);
  const res = await fetch(`${base}/events`, {
    signal: controller.signal,
    headers: lastEventId === undefined ? {} : { "last-event-id": lastEventId },
  });
  const reader = res.body!.pipeThrough(new TextDecoderStream()).getReader();
  let buffer = "";
  /** The next block of the stream, without its blank line. */
  async function next(): Promise<string> {
    while (!buffer.includes("\n\n")) {
      const { value, done } = await reader.read();
      if (done) throw new Error("the server ended the stream");
      buffer += value;
    }
    const [block] = buffer.split("\n\n", 1);
    buffer = buffer.slice(block!.length + 2);
    return block!;
  }
  return { res, next, disconnect: () => controller.abort() };
}

test("streams messages to every client", async () => {
  await start();
  const [a, b] = await Promise.all([connect(), connect()]);
  expect(a.res.status).toBe(200);
  expect(a.res.headers.get("content-type")).toMatch(/^text\/event-stream/);
  expect(a.res.headers.get("cache-control")).toMatch(/no-cache/);
  expect(feed.publish({ text: "line one\nline two" })).toBe(1);
  feed.publish("second");
  for (const client of [a, b]) {
    expect(await client.next()).toBe('id: 1\ndata: {"text":"line one\\nline two"}');
    expect(await client.next()).toBe('id: 2\ndata: "second"');
  }
});

test("a reconnecting client gets what it missed, then live messages", async () => {
  await start();
  for (const n of [1, 2, 3]) feed.publish(n);
  const client = await connect("1");
  feed.publish(4);
  expect([await client.next(), await client.next(), await client.next()]).toEqual([
    "id: 2\ndata: 2",
    "id: 3\ndata: 3",
    "id: 4\ndata: 4",
  ]);
});

test("a client that missed too much is told to reset", async () => {
  await start(60_000, 2);
  for (const n of [1, 2, 3, 4]) feed.publish(n);
  const late = await connect("1");
  expect([await late.next(), await late.next(), await late.next()]).toEqual([
    "event: reset\ndata: {}",
    "id: 3\ndata: 3",
    "id: 4\ndata: 4",
  ]);
  const justInTime = await connect("2");
  expect(await justInTime.next()).toBe("id: 3\ndata: 3");
});

test.each([undefined, "abc", "2"])("Last-Event-ID %s with nothing missed sends live messages only", async (id) => {
  await start();
  feed.publish("old");
  feed.publish("old");
  const client = await connect(id);
  feed.publish("new");
  expect(await client.next()).toBe('id: 3\ndata: "new"');
});

test("a quiet connection gets heartbeats", async () => {
  await start(20);
  const client = await connect();
  expect(await client.next()).toMatch(/^:/);
  expect(await client.next()).toMatch(/^:/);
});

test("a disconnect cleans up the subscription and the timer", async () => {
  // Counts every timer callback that uses our heartbeat delay, whichever timer function you chose.
  let beats = 0;
  for (const name of ["setInterval", "setTimeout"] as const) {
    const original = globalThis[name] as unknown as (callback: (...args: unknown[]) => void, ms?: number, ...args: unknown[]) => never;
    vi.spyOn(globalThis, name).mockImplementation(((callback: (...args: unknown[]) => void, ms?: number, ...rest: unknown[]) =>
      original((...args) => (ms === 23 && beats++, callback(...args)), ms, ...rest)) as never);
  }
  onTestFinished(() => void vi.restoreAllMocks());

  await start(23);
  const [a, b] = [await connect(), await connect()];
  expect(feed.subscriberCount()).toBe(2);
  a.disconnect();
  await vi.waitFor(() => expect(feed.subscriberCount()).toBe(1));
  feed.publish("still here");
  let block = await b.next();
  while (block.startsWith(":")) block = await b.next();
  expect(block).toBe('id: 1\ndata: "still here"');

  b.disconnect();
  await vi.waitFor(() => expect(feed.subscriberCount()).toBe(0));
  const sleep = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));
  await sleep(50);
  const before = beats;
  await sleep(150);
  expect(beats - before, "heartbeats after everybody left").toBe(0);
});
