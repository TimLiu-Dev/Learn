/**
 * The same notes resource in Fastify 5 with Zod 4. Notice how much of exercise 1 disappears.
 * The storage is passed in, so a test can hand you a broken one.
 *
 * Routes and success answers are the same as in exercise 1, without the 405 rule. In addition:
 * - `text` is trimmed, then must be 1 to 200 characters. Unknown keys are dropped, not stored.
 * - GET /notes accepts ?limit= (an integer from 1 to 100, default 20) and returns at most that many notes.
 * - `:id` must be a positive integer, otherwise 400.
 *
 * Every error is an RFC 9457 problem: content-type application/problem+json and a body with
 * `type` (use "about:blank"), `title` and `status` (the same number as the HTTP status).
 * - 400 for validation also has `errors`: [{ path: "text", message: "..." }]. Broken JSON is a plain 400 problem.
 * - 404 for an unknown note AND for an unknown route.
 * - 500 for anything unexpected. The real error message must never reach the client.
 *
 * You may wire Zod in by hand with setValidatorCompiler, or `npm install fastify-type-provider-zod` as in Lesson B02.
 */
import type { FastifyInstance } from "fastify";

export interface Note {
  id: number;
  text: string;
}

export interface NoteStore {
  list(limit: number): Promise<Note[]>;
  add(text: string): Promise<Note>;
  get(id: number): Promise<Note | undefined>;
  remove(id: number): Promise<boolean>;
}

export function buildApp(store: NoteStore): FastifyInstance {
  throw new Error("TODO: exercise 2");
}
