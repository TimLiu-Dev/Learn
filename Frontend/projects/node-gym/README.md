# Node Gym

The lesson labs imitate a server in plain JavaScript. Here you write real Node.js in TypeScript, and real tests check it.
The database is a real PostgreSQL too: PGlite runs it inside the Node process, so you need no Docker and no account.
The tests are already written. You need Node 24.7 or newer
(26 is best); `npm install` stops with EBADENGINE on an older one.

    npm install
    npm test          # re-runs on every save
    npm test tests/3  # only exercise 3
    npm run dev       # try exercise 1 with curl (edit play.ts)
    npm run check     # types + all tests

| # | Exercise | Do it after | Target time |
|---|----------|-------------|-------------|
| 1 | JSON API with `node:http` only | B07 | 40 min |
| 2 | The same API in Fastify: Zod, RFC 9457 errors | B07 (uses B02) | 35 min |
| 3 | Drizzle repository with keyset pagination | B08 (uses B03) | 40 min |
| 4 | Transaction that rolls back, and optimistic locking | B08 (uses B03) | 35 min |
| 5 | Login with argon2id, sessions, tenant isolation | B08 (uses B04) | 70 min |
| 6 | Signed webhook, delivered twice | B10 (uses B05) | 45 min |
| 7 | SSE with replay and cleanup | B10 (uses B05) | 50 min |
| 8 | Job queue with `FOR UPDATE SKIP LOCKED` | B10 (uses B05, B08) | 60 min |

Each file in `exercises/` starts with its spec. Tables are in `schema.ts`, the database setup in `db.ts`; you do not
change those two. Work without AI, and look at `solutions/` only after a real attempt. A few days later, delete your
version and do it again against the clock. When you can do 2, 4 and 5 from blank inside the target time, you are ready
for a mid-level backend coding round.

PGlite has one connection, so it cannot show two transactions racing. Exercises 4 and 8 say what the tests check instead.
Real projects run the same tests against a PostgreSQL container (Lesson B06).
