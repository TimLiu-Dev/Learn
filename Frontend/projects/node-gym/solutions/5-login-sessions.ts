import { argon2, createHash, randomBytes, timingSafeEqual } from "node:crypto";
import { promisify } from "node:util";
import cookie from "@fastify/cookie";
import { and, eq, gt } from "drizzle-orm";
import Fastify, { type FastifyInstance, type FastifyRequest } from "fastify";
import { z } from "zod";
import type { Db } from "../db.ts";
import { projects, sessions, users } from "../schema.ts";

const argon2Async = promisify(argon2);
const b64 = (bytes: Buffer) => bytes.toString("base64").replace(/=+$/, "");

export async function hashPassword(password: string): Promise<string> {
  const salt = randomBytes(16);
  const hash = await argon2Async("argon2id", {
    message: password,
    nonce: salt,
    memory: 19_456,
    passes: 2,
    parallelism: 1,
    tagLength: 32,
  });
  return `$argon2id$v=19$m=19456,t=2,p=1$${b64(salt)}$${b64(hash)}`;
}

export async function verifyPassword(password: string, stored: string): Promise<boolean> {
  const match = /^\$argon2id\$v=19\$m=(\d+),t=(\d+),p=(\d+)\$([^$]+)\$([^$]+)$/.exec(stored);
  if (!match) return false;
  const [, m, t, p, salt, hash] = match;
  const expected = Buffer.from(hash!, "base64");
  const actual = await argon2Async("argon2id", {
    message: password,
    nonce: Buffer.from(salt!, "base64"),
    memory: Number(m),
    passes: Number(t),
    parallelism: Number(p),
    tagLength: expected.length,
  });
  return timingSafeEqual(actual, expected);
}

const COOKIE = "__Host-sid";
const WEEK_SECONDS = 7 * 24 * 60 * 60;
const cookieOptions = { httpOnly: true, secure: true, sameSite: "lax", path: "/" } as const;
// A session token is 256 random bits, so nobody can guess it from a fast hash. Passwords need argon2id; this does not.
const sha256 = (value: string) => createHash("sha256").update(value).digest("hex");

const Login = z.object({ email: z.string().trim().toLowerCase(), password: z.string() });

export function buildApp(db: Db): FastifyInstance {
  const app = Fastify();
  app.register(cookie);
  const dummyHash = hashPassword("nobody");

  async function currentUser(req: FastifyRequest) {
    const token = req.cookies[COOKIE];
    if (!token) return undefined;
    const [user] = await db
      .select({ email: users.email, tenantId: users.tenantId })
      .from(sessions)
      .innerJoin(users, eq(users.id, sessions.userId))
      .where(and(eq(sessions.tokenHash, sha256(token)), gt(sessions.expiresAt, new Date())));
    return user;
  }

  app.post("/login", async (req, reply) => {
    const body = Login.safeParse(req.body);
    if (!body.success) return reply.code(400).send({ error: "email and password are required" });

    const [user] = await db.select().from(users).where(eq(users.email, body.data.email));
    const ok = await verifyPassword(body.data.password, user?.passwordHash ?? (await dummyHash));
    if (!user || !ok) return reply.code(401).send({ error: "Wrong email or password" });

    const token = randomBytes(32).toString("base64url");
    await db.insert(sessions).values({
      tokenHash: sha256(token),
      userId: user.id,
      expiresAt: new Date(Date.now() + WEEK_SECONDS * 1000),
    });
    return reply.setCookie(COOKIE, token, { ...cookieOptions, maxAge: WEEK_SECONDS }).code(204).send();
  });

  app.post("/logout", async (req, reply) => {
    const token = req.cookies[COOKIE];
    if (token) await db.delete(sessions).where(eq(sessions.tokenHash, sha256(token)));
    return reply.clearCookie(COOKIE, cookieOptions).code(204).send();
  });

  app.get("/me", async (req, reply) => {
    return (await currentUser(req)) ?? reply.code(401).send({ error: "Not logged in" });
  });

  app.get<{ Params: { id: string } }>("/projects/:id", async (req, reply) => {
    const user = await currentUser(req);
    if (!user) return reply.code(401).send({ error: "Not logged in" });

    const id = z.uuid().safeParse(req.params.id);
    // The tenant is part of the query, and it comes from the session, never from the request.
    const [project] = id.success
      ? await db
          .select({ id: projects.id, name: projects.name })
          .from(projects)
          .where(and(eq(projects.id, id.data), eq(projects.tenantId, user.tenantId)))
      : [];
    return project ?? reply.code(404).send({ error: "Project not found" });
  });

  return app;
}
