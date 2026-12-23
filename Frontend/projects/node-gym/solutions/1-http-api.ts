import { createServer, type IncomingMessage, type Server, type ServerResponse } from "node:http";

interface Note {
  id: number;
  text: string;
}

class HttpError extends Error {
  status: number;
  headers: Record<string, string>;
  constructor(status: number, message: string, headers: Record<string, string> = {}) {
    super(message);
    this.status = status;
    this.headers = headers;
  }
}

const MAX_BYTES = 10_240;

async function readJson(req: IncomingMessage): Promise<unknown> {
  const chunks: Buffer[] = [];
  let size = 0;
  for await (const chunk of req.iterator({ destroyOnReturn: false }) as AsyncIterable<Buffer>) {
    size += chunk.length;
    if (size > MAX_BYTES) {
      req.resume(); // throw the rest away, so the client can finish sending and read our answer
      throw new HttpError(413, "Body is larger than 10 KB");
    }
    chunks.push(chunk);
  }
  try {
    // Join the bytes first, then decode: decoding each chunk would break a character split across two.
    return JSON.parse(Buffer.concat(chunks).toString("utf8"));
  } catch {
    throw new HttpError(400, "Body is not valid JSON");
  }
}

function send(res: ServerResponse, status: number, body?: unknown, headers: Record<string, string> = {}) {
  if (body === undefined) {
    res.writeHead(status, headers).end();
    return;
  }
  res.writeHead(status, { ...headers, "content-type": "application/json; charset=utf-8" }).end(JSON.stringify(body));
}

export function createNotesServer(): Server {
  const notes = new Map<number, Note>();
  let nextId = 1;

  async function handle(req: IncomingMessage, res: ServerResponse) {
    const path = (req.url ?? "/").split("?")[0]!;

    if (path === "/notes") {
      if (req.method === "GET") return send(res, 200, [...notes.values()]);
      if (req.method === "POST") {
        const body = await readJson(req);
        const text = (body as { text?: unknown } | null)?.text;
        if (typeof text !== "string" || text.trim() === "") throw new HttpError(400, "text must be a non-empty string");
        const note = { id: nextId++, text };
        notes.set(note.id, note);
        return send(res, 201, note, { location: `/notes/${note.id}` });
      }
      throw new HttpError(405, "Method not allowed", { allow: "GET, POST" });
    }

    const match = /^\/notes\/(\d+)$/.exec(path);
    if (match) {
      const id = Number(match[1]);
      if (req.method !== "GET" && req.method !== "DELETE") {
        throw new HttpError(405, "Method not allowed", { allow: "GET, DELETE" });
      }
      const note = notes.get(id);
      if (!note) throw new HttpError(404, "Note not found");
      if (req.method === "GET") return send(res, 200, note);
      notes.delete(id);
      return send(res, 204);
    }

    throw new HttpError(404, "Not found");
  }

  return createServer((req, res) => {
    // node:http ignores a returned promise, so this catch is the only thing between a bug and a dead process.
    handle(req, res).catch((err: unknown) => {
      if (err instanceof HttpError) return send(res, err.status, { error: err.message }, err.headers);
      console.error(err);
      send(res, 500, { error: "Internal server error" });
    });
  });
}
