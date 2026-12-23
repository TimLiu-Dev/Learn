import { createTaskRepository, InvalidCursorError } from "#gym/3-keyset-pagination";
import { createDb } from "../db.ts";
import { tasks } from "../schema.ts";

const { db, reset, close } = await createDb();
const repo = createTaskRepository(db);
beforeEach(reset);
afterAll(close);

const at = (micros: number) => `2027-01-01 10:00:00.${String(micros).padStart(6, "0")}+00`;
const seed = (times: string[]) =>
  db.insert(tasks).values(times.map((createdAt, i) => ({ title: `t${i}`, createdAt })));

async function readAll(limit: number) {
  const titles: string[] = [];
  let cursor: string | undefined;
  for (let page = 0; page < 50; page++) {
    const result = await repo.list({ limit, cursor });
    titles.push(...result.items.map((t) => t.title));
    if (result.nextCursor === null) return titles;
    cursor = result.nextCursor;
  }
  throw new Error("nextCursor never became null");
}

test("create returns the stored row", async () => {
  const task = await repo.create("Write tests");
  expect(task).toEqual({ id: expect.stringMatching(/^[0-9a-f-]{36}$/), title: "Write tests", createdAt: expect.any(String) });
  expect((await repo.list({ limit: 10 })).items).toEqual([task]);
});

test("pages newest first and ends with null, also on an exactly full last page", async () => {
  await seed([at(100), at(200), at(300), at(400)]);
  const first = await repo.list({ limit: 2 });
  expect(first.items.map((t) => t.title)).toEqual(["t3", "t2"]);
  const second = await repo.list({ limit: 2, cursor: first.nextCursor! });
  expect(second.items.map((t) => t.title)).toEqual(["t1", "t0"]);
  expect(second.nextCursor).toBeNull();
  await reset();
  expect(await repo.list({ limit: 2 })).toEqual({ items: [], nextCursor: null });
});

test("rows with the same createdAt are neither lost nor repeated", async () => {
  await seed(Array(7).fill(at(5)));
  expect((await readAll(2)).sort()).toEqual(["t0", "t1", "t2", "t3", "t4", "t5", "t6"]);
});

test("rows one microsecond apart are neither lost nor repeated", async () => {
  await seed([at(1), at(2), at(3), at(4), at(5)]);
  expect(await readAll(2)).toEqual(["t4", "t3", "t2", "t1", "t0"]);
});

test("a new row between two requests does not shift page 2", async () => {
  await seed([at(1), at(2), at(3), at(4)]);
  const first = await repo.list({ limit: 2 });
  await seed([at(900)]);
  const second = await repo.list({ limit: 2, cursor: first.nextCursor! });
  expect(second.items.map((t) => t.title)).toEqual(["t1", "t0"]);
});

test("the cursor is URL-safe and checked", async () => {
  await seed([at(1), at(2)]);
  const { nextCursor } = await repo.list({ limit: 1 });
  expect(encodeURIComponent(nextCursor!)).toBe(nextCursor);
  const b64 = (value: unknown) => Buffer.from(JSON.stringify(value)).toString("base64url");
  for (const bad of ["", "garbage", b64({}), b64(["x", "y"]), b64(null)]) {
    await expect(repo.list({ limit: 1, cursor: bad }), `cursor ${JSON.stringify(bad)}`).rejects.toBeInstanceOf(InvalidCursorError);
  }
});
