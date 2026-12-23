import type { FastifyInstance } from "fastify";
import { buildApp, type Note, type NoteStore } from "#gym/2-fastify-api";

function memoryStore(): NoteStore {
  const notes: Note[] = [];
  let nextId = 1;
  return {
    list: async (limit) => notes.slice(0, limit),
    add: async (text) => {
      const note = { id: nextId++, text };
      notes.push(note);
      return note;
    },
    get: async (id) => notes.find((n) => n.id === id),
    remove: async (id) => {
      const index = notes.findIndex((n) => n.id === id);
      if (index >= 0) notes.splice(index, 1);
      return index >= 0;
    },
  };
}

let app: FastifyInstance;
beforeEach(() => {
  app = buildApp(memoryStore());
});
afterEach(() => app?.close());

const post = (payload: object | string) =>
  app.inject({ method: "POST", url: "/notes", headers: { "content-type": "application/json" }, payload });

function expectProblem(res: Awaited<ReturnType<typeof post>>, status: number) {
  expect(res.statusCode).toBe(status);
  expect(res.headers["content-type"]).toMatch(/^application\/problem\+json/);
  expect(res.json()).toMatchObject({ type: "about:blank", title: expect.any(String), status });
}

test("create, read, list, delete", async () => {
  const created = await post({ text: "  Buy milk ", admin: true });
  expect(created.statusCode).toBe(201);
  expect(created.headers.location).toBe("/notes/1");
  expect(created.json()).toEqual({ id: 1, text: "Buy milk" });

  expect((await app.inject("/notes/1")).json()).toEqual({ id: 1, text: "Buy milk" });
  expect((await app.inject("/notes")).json()).toEqual([{ id: 1, text: "Buy milk" }]);
  expect((await app.inject({ method: "DELETE", url: "/notes/1" })).statusCode).toBe(204);
  expectProblem(await app.inject({ method: "DELETE", url: "/notes/1" }), 404);
});

test("limit is coerced, defaulted and bounded", async () => {
  for (let i = 0; i < 25; i++) await post({ text: `n${i}` });
  expect((await app.inject("/notes")).json()).toHaveLength(20);
  expect((await app.inject("/notes?limit=3")).json()).toHaveLength(3);
  for (const bad of ["0", "101", "abc", "1.5"]) expectProblem(await app.inject(`/notes?limit=${bad}`), 400);
});

test("validation problems name the field", async () => {
  for (const body of [{}, { text: "   " }, { text: 5 }, { text: "a".repeat(201) }]) {
    const res = await post(body);
    expectProblem(res, 400);
    expect(res.json().errors).toContainEqual({ path: "text", message: expect.any(String) });
  }
  expectProblem(await app.inject("/notes/abc"), 400);
});

test("broken JSON, unknown notes and unknown routes are problems too", async () => {
  expectProblem(await post("{oops"), 400);
  expectProblem(await app.inject("/notes/99"), 404);
  expectProblem(await app.inject("/nope"), 404);
});

test("an unexpected error is a 500 that leaks nothing", async () => {
  const quiet = vi.spyOn(console, "error").mockImplementation(() => {});
  const broken = buildApp({ ...memoryStore(), list: () => Promise.reject(new Error("password=hunter2 at 10.0.0.5")) });
  const res = await broken.inject("/notes");
  expectProblem(res, 500);
  expect(res.body).not.toContain("hunter2");
  quiet.mockRestore();
});
