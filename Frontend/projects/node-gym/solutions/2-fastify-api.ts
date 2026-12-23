import { STATUS_CODES } from "node:http";
import Fastify, { type FastifyInstance, type FastifyReply } from "fastify";
import { z } from "zod";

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

const CreateNote = z.object({ text: z.string().trim().min(1).max(200) });
const IdParams = z.object({ id: z.coerce.number().int().positive() });
const ListQuery = z.object({ limit: z.coerce.number().int().min(1).max(100).default(20) });

function problem(reply: FastifyReply, status: number, extra: Record<string, unknown> = {}) {
  return reply
    .code(status)
    .type("application/problem+json")
    .send({ type: "about:blank", title: STATUS_CODES[status], status, ...extra });
}

export function buildApp(store: NoteStore): FastifyInstance {
  const app = Fastify();

  // One place where every input is parsed. A ZodError returned here lands in setErrorHandler.
  app.setValidatorCompiler<z.ZodType>(({ schema }) => (data) => {
    const result = schema.safeParse(data);
    return result.success ? { value: result.data } : { error: result.error };
  });

  app.setErrorHandler((err: unknown, _req, reply) => {
    if (err instanceof z.ZodError) {
      const errors = err.issues.map((i) => ({ path: i.path.join("."), message: i.message }));
      return problem(reply, 400, { errors });
    }
    // Fastify's own errors (broken JSON, body too large) carry a 4xx statusCode.
    const status = (err as { statusCode?: number }).statusCode ?? 500;
    if (status < 500) return problem(reply, status);
    console.error(err);
    return problem(reply, 500);
  });
  app.setNotFoundHandler((_req, reply) => problem(reply, 404));

  app.get<{ Querystring: z.infer<typeof ListQuery> }>("/notes", { schema: { querystring: ListQuery } }, (req) =>
    store.list(req.query.limit),
  );

  app.post<{ Body: z.infer<typeof CreateNote> }>("/notes", { schema: { body: CreateNote } }, async (req, reply) => {
    const note = await store.add(req.body.text);
    return reply.code(201).header("location", `/notes/${note.id}`).send(note);
  });

  app.get<{ Params: z.infer<typeof IdParams> }>("/notes/:id", { schema: { params: IdParams } }, async (req, reply) => {
    const note = await store.get(req.params.id);
    return note ?? problem(reply, 404, { detail: "Note not found" });
  });

  app.delete<{ Params: z.infer<typeof IdParams> }>("/notes/:id", { schema: { params: IdParams } }, async (req, reply) => {
    const removed = await store.remove(req.params.id);
    return removed ? reply.code(204).send() : problem(reply, 404, { detail: "Note not found" });
  });

  return app;
}
