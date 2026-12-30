// Tests with a fake model server. No real model is needed.
//
//     node --test                 your files
//     SOLUTION=1 node --test      the answer
import assert from "node:assert/strict";
import http from "node:http";
import type { AddressInfo } from "node:net";
import { after, before, test } from "node:test";
import type { AgentEvent, ChatState } from "./shared.ts";

const folder = process.env.SOLUTION ? "./solution/" : "./";
const { EMPTY, EventParser, readEvents, reduce } = await import(`${folder}shared.ts`) as typeof import("./shared.ts");
const { createApp, makeTools } = await import(`${folder}server.ts`) as typeof import("./server.ts");
const KEY = "secret-key-123";
console.error = () => {}; // the server writes details there

// The fake model does what the last message says: "call TOOL NAME", "forever", "break", "status 401". Otherwise it says "Hello 👋".
let modelClosed = false, seenKey: string | undefined;
const fakeModel = http.createServer(async (request, response) => {
  let text = "";
  for await (const piece of request) text += piece;
  seenKey = request.headers.authorization;
  const last = JSON.parse(text).messages.at(-1);
  const status = /status (\d+)/.exec(last.content)?.[1];
  if (status) return void response.writeHead(Number(status)).end(`no: ${KEY}`);
  response.writeHead(200, { "Content-Type": "text/event-stream" });
  const send = (delta: object, finish_reason: string | null = null) => response.write(`data: ${JSON.stringify({ choices: [{ delta, finish_reason }] })}\n\n`);
  const call = /^call (\w+) ?(\S*)/.exec(last.content);
  if (last.role === "user" && call) {
    send({ tool_calls: [{ index: 0, id: "c1", function: { name: call[1], arguments: "" } }] });
    const input = JSON.stringify(call[2] ? { name: call[2] } : {});
    for (const piece of input.match(/.{1,5}/g)!) send({ tool_calls: [{ index: 0, function: { arguments: piece } }] });
    send({}, "tool_calls");
  } else if (last.content === "forever") {
    modelClosed = false;
    const timer = setInterval(() => send({ content: "and " }), 20);
    response.on("close", () => { clearInterval(timer); modelClosed = true; });
    return;
  } else if (last.content === "break") {
    send({ content: "half an ans" });
    return void setTimeout(() => response.destroy(), 30);
  } else {
    send({ content: "Hello " });
    await new Promise((resolve) => setTimeout(resolve, 150));
    send({ content: last.role === "tool" ? `result: ${last.content}` : "👋" });
    send({}, "stop");
  }
  response.end("data: [DONE]\n\n");
});

const { notes, tools } = makeTools();
let app: http.Server, home = "";
const listen = (server: http.Server) => new Promise<string>((resolve) => server.listen(0, "127.0.0.1", () => resolve(`http://127.0.0.1:${(server.address() as AddressInfo).port}`)));
before(async () => { app = createApp({ base: await listen(fakeModel), key: KEY, name: "fake" }, tools); home = await listen(app); });
after(() => { for (const server of [app, fakeModel]) { server.closeAllConnections(); server.close(); } });

const post = (path: string, body: object, options: RequestInit = {}) => fetch(home + path, { method: "POST", body: JSON.stringify(body), ...options });
async function talk(text: string, onEvent: (event: AgentEvent) => unknown = () => {}) {
  const events: AgentEvent[] = [];
  const response = await post("/api/chat", { chat: crypto.randomUUID(), text }, { signal: AbortSignal.timeout(3000) });
  for await (const data of readEvents(response.body!)) { events.push(JSON.parse(data)); await onEvent(events.at(-1)!); }
  return events;
}
const until = async (check: () => boolean, ms = 1500) => { for (const end = Date.now() + ms; !check() && Date.now() < end;) await new Promise((r) => setTimeout(r, 10)); return check(); };

test("1. The parser finds the same events, wherever the text breaks", () => {
  const text = ": hello\r\n\r\ndata: {\"a\":1}\r\n\r\nevent: x\ndata: one\ndata: two\n\ndata:three\n\ndata: not complete";
  for (let cut = 0; cut <= text.length; cut++) {
    const parser = new EventParser();
    assert.deepEqual([...parser.push(text.slice(0, cut)), ...parser.push(text.slice(cut))], ['{"a":1}', "one\ntwo", "three"], `break after ${cut} letters`);
  }
});

test("2. A break in the middle of an emoji does no damage", async () => {
  const bytes = new TextEncoder().encode("data: 👋 é\n\n");
  const body = new ReadableStream<Uint8Array>({ start(c) { for (const byte of bytes) c.enqueue(Uint8Array.of(byte)); c.close(); } });
  const found = [];
  for await (const data of readEvents(body)) found.push(data);
  assert.deepEqual(found, ["👋 é"]);
});

test("3. The state: text grows, steps get their result, a stop ends everything", () => {
  const steps = (...actions: Parameters<typeof reduce>[1][]) => actions.reduce<ChatState>(reduce, EMPTY);
  const start = [{ type: "send", text: "hi" }, { type: "text", text: "Let me " }, { type: "text", text: "look." }, { type: "step", id: "1", name: "read_note", input: "{}" }] as const;
  let state = steps(...start);
  assert.deepEqual(state.items.map((i) => i.kind), ["user", "assistant", "step"]);
  assert.equal((state.items[1] as { text: string }).text, "Let me look.");
  state = steps(...start, { type: "result", id: "1", ok: false, text: "no note" }, { type: "text", text: "Sorry" }, { type: "done" });
  assert.deepEqual([(state.items[2] as { status: string }).status, state.items.length, state.busy], ["failed", 4, false]);
  state = steps(...start, { type: "approval", id: "q", question: "Delete?" }, { type: "stopped" }, { type: "text", text: "late" });
  assert.deepEqual([(state.items[2] as { status: string }).status, state.items.length, state.busy, state.question], ["stopped", 3, false, null]);
  assert.deepEqual(EMPTY.items, [], "reduce must not change the old state");
});

test("4. The answer arrives in pieces, not at the end", async () => {
  let first = 0, end = 0;
  const events = await talk("hi", (event) => { if (event.type === "text") first ||= Date.now(); else end = Date.now(); });
  assert.equal(events.map((e) => (e.type === "text" ? e.text : "|")).join(""), "Hello 👋|");
  assert.ok(end - first > 80, "the first piece must arrive before the last one is written");
});

test("5. A tool call is a step with a result", async () => {
  const events = await talk("call read_note shopping");
  assert.deepEqual(events.slice(0, 2).map((e) => e.type), ["step", "result"]);
  assert.match(JSON.stringify(events[1]), /coffee/);
});

test("6. Deleting waits for a yes", async () => {
  const events = await talk("call delete_note shopping", async (event) => {
    if (event.type !== "approval") return;
    assert.ok(notes.has("shopping"), "nothing is deleted before the answer");
    assert.equal((await post("/api/answer", { id: "guess", yes: true })).status, 404);
    assert.equal((await post("/api/answer", { id: event.id, yes: true })).status, 200);
  });
  assert.ok(events.some((e) => e.type === "approval"), "there was no question");
  assert.ok(!notes.has("shopping"));
});

test("7. No means no, and so does everything that is not exactly yes", async () => {
  for (const yes of [false, "true", undefined]) {
    const events = await talk("call delete_note talk", async (event) => { if (event.type === "approval") await post("/api/answer", { id: event.id, yes }); });
    assert.ok(events.some((e) => e.type === "result" && !e.ok), "the step must fail");
    assert.ok(notes.has("talk"));
  }
});

test("8. Stop reaches the model server", async () => {
  const stop = new AbortController();
  const response = await post("/api/chat", { chat: "s", text: "forever" }, { signal: stop.signal });
  await response.body!.getReader().read();
  stop.abort();
  assert.ok(await until(() => modelClosed), "the model still writes after 1.5 seconds");
});

test("9. Stop during a question: the question is closed and nothing happens", async () => {
  const stop = new AbortController();
  const response = await post("/api/chat", { chat: "q", text: "call delete_note talk" }, { signal: stop.signal });
  let id = "";
  for await (const data of readEvents(response.body!)) { const event = JSON.parse(data); if (event.type === "approval") { id = event.id; break; } }
  assert.ok(id, "there was no question");
  stop.abort();
  await new Promise((r) => setTimeout(r, 100));
  assert.equal((await post("/api/answer", { id, yes: true })).status, 404);
  assert.ok(notes.has("talk"));
});

test("10. Errors are sentences for a person", async () => {
  const message = async (text: string) => { const last = (await talk(text)).at(-1)!; assert.equal(last.type, "error"); return (last as { message: string }).message; };
  assert.match(await message("status 401"), /key/);
  assert.match(await message("status 503"), /again/);
  assert.match(await message("break"), /again/);
  for (const text of ["status 401", "status 503"]) assert.doesNotMatch(await message(text), new RegExp(`${KEY}|HTTP|Error:`));
  const alone = createApp({ base: "http://127.0.0.1:9", key: KEY, name: "x" }, tools);
  const old = home;
  try { home = await listen(alone); assert.match(await message("hi"), /does not answer/); } finally { home = old; alone.close(); }
});

test("11. The key never goes to the browser", async () => {
  let everything = "";
  for (const path of ["/", "/page.ts", "/shared.ts", "/style.css", "/server.ts", "/package.json"]) everything += await (await fetch(home + path)).text();
  everything += JSON.stringify(await talk("hi")) + JSON.stringify(await talk("status 500"));
  assert.equal(seenKey, `Bearer ${KEY}`);
  assert.ok(!everything.includes(KEY));
});

test("12. Another website cannot use the app", async () => {
  assert.equal((await post("/api/chat", { chat: "x", text: "hi" }, { headers: { Origin: "https://evil.example" } })).status, 403);
});
