/**
 * A JSON API with node:http only. No framework, so you see everything Fastify and Express do for you.
 * Notes live in memory (a Map). A note is { id: number, text: string }; ids start at 1 for each server.
 *
 * GET    /notes       200 and an array, oldest first
 * POST   /notes       201, the note as JSON, and a `Location: /notes/<id>` header. Body: { "text": "..." }
 * GET    /notes/:id   200 and the note, or 404
 * DELETE /notes/:id   204 and an empty body, or 404
 *
 * - Every body, errors included, is sent as application/json. Errors look like { "error": "a message" }.
 * - 400 when the body is not valid JSON, or `text` is missing, not a string, or only spaces.
 * - 413 when the body is over 10 KB (10_240 bytes). Do not keep the rest of it in memory.
 * - 404 for an unknown path. 405 plus an `Allow` header for a known path with another method.
 * - The path may carry a query string: /notes?x=1 is still /notes.
 * - A body arrives in chunks, and one emoji can be split across two of them.
 */
import type { Server } from "node:http";

export function createNotesServer(): Server {
  throw new Error("TODO: exercise 1");
}
