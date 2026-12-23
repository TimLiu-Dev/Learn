import { argon2Sync, createHash } from "node:crypto";
import type { FastifyInstance } from "fastify";
import { buildApp, hashPassword, verifyPassword } from "#gym/5-login-sessions";
import { createDb } from "../db.ts";
import { projects, sessions, users } from "../schema.ts";

const { db, reset, close } = await createDb();
afterAll(close);

describe("passwords", () => {
  test("hash has the standard form and a fresh salt", async () => {
    const [a, b] = await Promise.all([hashPassword("correct horse"), hashPassword("correct horse")]);
    expect(a).toMatch(/^\$argon2id\$v=19\$m=19456,t=2,p=1\$[A-Za-z0-9+/]{22}\$[A-Za-z0-9+/]{43}$/);
    expect(a).not.toBe(b);
    expect(await verifyPassword("correct horse", a)).toBe(true);
    expect(await verifyPassword("Correct horse", a)).toBe(false);
  });

  test("verify uses the cost stored in the hash", async () => {
    const nonce = Buffer.from("0123456789abcdef");
    const hash = argon2Sync("argon2id", { message: "old", nonce, memory: 8192, passes: 3, parallelism: 1, tagLength: 32 });
    const b64 = (bytes: Buffer) => bytes.toString("base64").replaceAll("=", "");
    const stored = `$argon2id$v=19$m=8192,t=3,p=1$${b64(nonce)}$${b64(hash)}`;
    expect(await verifyPassword("old", stored)).toBe(true);
    expect(await verifyPassword("new", stored)).toBe(false);
    expect(await verifyPassword("old", "not a hash")).toBe(false);
  });
});

describe("app", () => {
  let app: FastifyInstance;
  let ids: { mine: string; theirs: string };

  beforeEach(async () => {
    await reset();
    app = buildApp(db);
    await db.insert(users).values({ tenantId: "acme", email: "ana@acme.test", passwordHash: await hashPassword("pa55word!") });
    const rows = await db
      .insert(projects)
      .values([{ tenantId: "acme", name: "Rocket" }, { tenantId: "globex", name: "Secret" }])
      .returning();
    ids = { mine: rows[0]!.id, theirs: rows[1]!.id };
  });
  afterEach(() => app?.close());

  const post = (url: string, payload: object, cookies = {}) => app.inject({ method: "POST", url, payload, cookies });
  async function login() {
    const res = await post("/login", { email: "ana@acme.test", password: "pa55word!" });
    expect(res.statusCode).toBe(204);
    return { "__Host-sid": res.cookies.find((c) => c.name === "__Host-sid")!.value };
  }

  test("login sets a hardened cookie and stores only its hash", async () => {
    const res = await post("/login", { email: " Ana@Acme.test ", password: "pa55word!" });
    expect(res.statusCode).toBe(204);
    const cookie = res.cookies.find((c) => c.name === "__Host-sid")!;
    expect(cookie).toMatchObject({ httpOnly: true, secure: true, sameSite: "Lax", path: "/", maxAge: 604_800 });
    expect(cookie.value).toMatch(/^[A-Za-z0-9_-]{43}$/);

    const [row] = await db.select().from(sessions);
    expect(row!.tokenHash).toBe(createHash("sha256").update(cookie.value).digest("hex"));
    expect(Math.abs(row!.expiresAt.getTime() - Date.now() - 604_800_000)).toBeLessThan(60_000);
  });

  test("wrong password and unknown email look the same", async () => {
    const wrong = await post("/login", { email: "ana@acme.test", password: "nope" });
    const unknown = await post("/login", { email: "zoe@acme.test", password: "nope" });
    expect([wrong.statusCode, unknown.statusCode]).toEqual([401, 401]);
    expect(wrong.body).toBe(unknown.body);
    expect(wrong.cookies).toEqual([]);
    expect((await post("/login", { email: "ana@acme.test" })).statusCode).toBe(400);
  });

  test("the session identifies the user until it expires", async () => {
    const cookies = await login();
    const me = await app.inject({ url: "/me", cookies });
    expect(me.json()).toEqual({ email: "ana@acme.test", tenantId: "acme" });

    expect((await app.inject("/me")).statusCode).toBe(401);
    expect((await app.inject({ url: "/me", cookies: { "__Host-sid": "guess" } })).statusCode).toBe(401);
    await db.update(sessions).set({ expiresAt: new Date(Date.now() - 1000) });
    expect((await app.inject({ url: "/me", cookies })).statusCode).toBe(401);
  });

  test("logout kills the session on the server", async () => {
    const cookies = await login();
    const out = await post("/logout", {}, cookies);
    expect(out.statusCode).toBe(204);
    expect(out.cookies).toMatchObject([{ name: "__Host-sid", value: "", path: "/" }]);
    expect(await db.select().from(sessions)).toEqual([]);
    expect((await app.inject({ url: "/me", cookies })).statusCode).toBe(401);
  });

  test("another tenant's project does not exist for you", async () => {
    const cookies = await login();
    const mine = await app.inject({ url: `/projects/${ids.mine}`, cookies });
    expect(mine.json()).toEqual({ id: ids.mine, name: "Rocket" });

    const theirs = await app.inject({ url: `/projects/${ids.theirs}`, cookies });
    const missing = await app.inject({ url: `/projects/${crypto.randomUUID()}`, cookies });
    expect([theirs.statusCode, missing.statusCode]).toEqual([404, 404]);
    expect(theirs.body).toBe(missing.body);
    expect((await app.inject({ url: "/projects/not-a-uuid", cookies })).statusCode).toBe(404);
    expect((await app.inject(`/projects/${ids.mine}`)).statusCode).toBe(401);
  });
});
