/**
 * Email and password login with a server-side session. Tables: users, sessions and projects in schema.ts.
 *
 * hashPassword(password)  argon2id from node:crypto (Node 24.7+), 19 MiB (19456), 2 passes, 1 lane, 32-byte tag,
 *   and a new random 16-byte salt each time. Return the standard text form, base64 without the "=" padding:
 *     $argon2id$v=19$m=19456,t=2,p=1$<salt>$<hash>
 * verifyPassword(password, stored)  true or false. Use the m, t and p from `stored`, so that you can raise the
 *   cost later without locking out old users. Compare with timingSafeEqual. An unreadable `stored` gives false.
 *
 * buildApp(db), a Fastify app:
 * POST /login         { email, password } -> 204 and the cookie. Otherwise 401.
 * GET  /me            200 { email, tenantId }
 * POST /logout        204, deletes the session row and clears the cookie
 * GET  /projects/:id  200 { id, name } when the project belongs to the user's tenant
 *
 * - The email is matched without looking at case or surrounding spaces (it is stored in lower case).
 * - Cookie: `__Host-sid`, HttpOnly, Secure, SameSite=Lax, Path=/, valid for 7 days. Its value is 32 random bytes, base64url.
 * - The database stores only the SHA-256 of that value, as hex. A leaked table must not let anyone log in.
 * - No cookie, an unknown one or an expired session: 401 on every route except /login and /logout.
 * - Wrong password and unknown email give exactly the same 401. Do the hashing work for an unknown email too,
 *   or the response time tells an attacker which emails exist (not tested here: timing tests are flaky).
 * - Someone else's project gives exactly the same 404 as one that does not exist. An id that is no UUID: 404 as well.
 * - A login body without two strings is a 400.
 *
 * A real app adds a rate limit on /login (Lesson B04).
 */
import type { FastifyInstance } from "fastify";
import type { Db } from "../db.ts";

export async function hashPassword(password: string): Promise<string> {
  throw new Error("TODO: exercise 5");
}

export async function verifyPassword(password: string, stored: string): Promise<boolean> {
  throw new Error("TODO: exercise 5");
}

export function buildApp(db: Db): FastifyInstance {
  throw new Error("TODO: exercise 5");
}
