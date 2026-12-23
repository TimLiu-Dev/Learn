import { once } from "node:events";
import { request, type Server } from "node:http";
import type { AddressInfo } from "node:net";
import { createNotesServer } from "#gym/1-http-api";

let server: Server;
let base: string;

beforeEach(async () => {
  server = createNotesServer().listen(0, "127.0.0.1");
  await once(server, "listening");
  base = `http://127.0.0.1:${(server.address() as AddressInfo).port}`;
});
afterEach(() => {
  server?.closeAllConnections();
  server?.close();
});

const post = (body: string) =>
  fetch(`${base}/notes`, { method: "POST", headers: { "content-type": "application/json" }, body });

test("creates a note and reads it back", async () => {
  const created = await post(JSON.stringify({ text: "Buy milk" }));
  expect(created.status).toBe(201);
  expect(created.headers.get("location")).toBe("/notes/1");
  expect(created.headers.get("content-type")).toMatch(/^application\/json/);
  expect(await created.json()).toEqual({ id: 1, text: "Buy milk" });

  await post(JSON.stringify({ text: "Call Ana" }));
  const list = await fetch(`${base}/notes?x=1`);
  expect(list.status).toBe(200);
  expect(await list.json()).toEqual([
    { id: 1, text: "Buy milk" },
    { id: 2, text: "Call Ana" },
  ]);
  expect(await (await fetch(`${base}/notes/2`)).json()).toEqual({ id: 2, text: "Call Ana" });
});

test("deletes a note once", async () => {
  await post(JSON.stringify({ text: "Temporary" }));
  const first = await fetch(`${base}/notes/1`, { method: "DELETE" });
  expect(first.status).toBe(204);
  expect(await first.text()).toBe("");
  expect((await fetch(`${base}/notes/1`, { method: "DELETE" })).status).toBe(404);
  expect((await fetch(`${base}/notes/1`)).status).toBe(404);
});

test.each([["{oops"], [""], ["null"], ["{}"], ['{"text":5}'], ['{"text":"   "}']])("rejects body %j with 400", async (body) => {
  const res = await post(body);
  expect(res.status).toBe(400);
  expect(await res.json()).toEqual({ error: expect.any(String) });
  expect(await (await fetch(`${base}/notes`)).json()).toEqual([]);
});

test("rejects a body over 10 KB with 413 and keeps serving", async () => {
  const res = await post(JSON.stringify({ text: "a".repeat(20_000) }));
  expect(res.status).toBe(413);
  expect((await post(JSON.stringify({ text: "a".repeat(9_000) }))).status).toBe(201);
});

test("404 for unknown paths, 405 with Allow for unknown methods", async () => {
  const missing = await fetch(`${base}/nope`);
  expect(missing.status).toBe(404);
  expect(await missing.json()).toEqual({ error: expect.any(String) });

  const wrong = await fetch(`${base}/notes`, { method: "PUT" });
  expect(wrong.status).toBe(405);
  expect(wrong.headers.get("allow")).toMatch(/GET/);
  expect(wrong.headers.get("allow")).toMatch(/POST/);
  const wrongItem = await fetch(`${base}/notes/1`, { method: "PUT" });
  expect(wrongItem.status).toBe(405);
  expect(wrongItem.headers.get("allow")).toMatch(/DELETE/);
});

test("survives an emoji split across two chunks", async () => {
  const bytes = Buffer.from(JSON.stringify({ text: "ok 👍" }));
  const cut = bytes.indexOf(0xf0) + 2; // the middle of the four emoji bytes
  const text = await new Promise<string>((resolve, reject) => {
    const req = request(`${base}/notes`, { method: "POST" }, async (res) => {
      const parts: Buffer[] = [];
      for await (const part of res) parts.push(part);
      resolve(JSON.parse(Buffer.concat(parts).toString()).text);
    });
    req.on("error", reject);
    req.write(bytes.subarray(0, cut));
    setTimeout(() => req.end(bytes.subarray(cut)), 30);
  });
  expect(text).toBe("ok 👍");
});
