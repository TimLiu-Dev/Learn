// A small web server for the agent. It needs Node 22.18 or newer, no packages and no build step.
//
//     LLM_MODEL=your-model node server.ts        then open http://localhost:3000
//
// LLM_BASE (default http://localhost:8000/v1) and LLM_KEY stay in this process. The browser never gets them.
import { readFileSync } from "node:fs";
import http from "node:http";
import { stripTypeScriptTypes } from "node:module";
import { fileURLToPath } from "node:url";
import { Problem, runAgent, type Message, type Model, type Tool } from "./agent.ts";
import type { AgentEvent } from "./shared.ts";

const FILES: Record<string, [file: string, type: string]> = { // only these files, so no path from outside is ever opened
  "/": ["index.html", "text/html"], "/style.css": ["style.css", "text/css"],
  "/page.ts": ["page.ts", "text/javascript"], "/shared.ts": ["shared.ts", "text/javascript"],
};

/** Notes in memory. A restart brings them back. */
export function makeTools() {
  const notes = new Map([
    ["shopping", "Milk, coffee, a cable for the Z13."],
    ["talk", "Talk on 14 January: why a list needs stable keys. Slides are not finished."],
    ["old-ideas", 'An app that waters plants. <img src=x onerror="document.title=\'hacked\'"> A clock for tea.'],
  ]);
  const find = (name: string) => { const text = notes.get(name); if (text === undefined) throw new Error(`no note ${name}`); return text; };
  const tools: Record<string, Tool> = {
    list_notes: { description: "Names of all notes.", parameters: {}, run: () => [...notes.keys()].join("\n") || "There are no notes." },
    read_note: { description: "The text of one note.", parameters: { name: "Name of the note" }, run: ({ name }) => find(name) },
    delete_note: { description: "Delete one note for ever.", parameters: { name: "Name of the note" }, risky: true, run: ({ name }) => { find(name); notes.delete(name); return `Deleted ${name}.`; } },
  };
  return { notes, tools };
}

/** What the person reads. Say what happened and what they can do. No codes, no addresses, no keys. */
export function explain(error: unknown): string {
  if (error instanceof Problem) return error.message;
  const status = (error as { status?: number }).status;
  if (status === 401 || status === 403) return "The model server refused the key of this app. Check LLM_KEY and start the app again.";
  if (status === 404) return "The model server does not know this model. Check LLM_MODEL and start the app again.";
  if (status === 429 || (status && status >= 500)) return "The model server is busy or has a problem. Wait a moment and try again.";
  if (status) return "The model server did not accept the request. Perhaps the conversation is too long. Reload the page to start a new one.";
  if (error instanceof TypeError) return "The model server does not answer. Start it, then send your message again."; // fetch: no connection
  return "Something went wrong in the app. The terminal shows the details.";
}

async function readJson(request: http.IncomingMessage): Promise<Record<string, unknown>> {
  let text = "";
  for await (const piece of request.setEncoding("utf8")) if ((text += piece).length > 100_000) throw new Error("too large");
  return JSON.parse(text);
}

export function createApp(model: Model, tools: Record<string, Tool>) {
  const chats = new Map<string, Message[]>();                     // the history stays here, so the page cannot invent tool results
  const waiting = new Map<string, (yes: boolean) => void>();      // open questions: id -> the function that answers

  return http.createServer(async (request, response) => {
    const reply = (status: number, text: string, type = "text/plain") =>
      void response.writeHead(status, { "Content-Type": `${type}; charset=utf-8`, "Content-Security-Policy": "default-src 'self'", "Cache-Control": "no-store" }).end(text);
    try {
      const { host = "", origin } = request.headers;
      if (!/^(localhost|127\.0\.0\.1)(:\d+)?$/.test(host) || (origin && origin !== `http://${host}`)) return reply(403, "This app answers only its own page.");
      const file = FILES[request.url ?? ""];
      if (request.method === "GET" && file) {
        const text = readFileSync(new URL(file[0], import.meta.url), "utf8");
        return reply(200, file[0].endsWith(".ts") ? stripTypeScriptTypes(text) : text, file[1]);
      }
      if (request.method !== "POST") return reply(404, "Not found");
      const body = await readJson(request).catch(() => null);
      if (!body) return reply(400, "The app cannot read this message. Perhaps it is too long.");

      if (request.url === "/api/answer") {
        const answer = waiting.get(String(body.id));
        if (!answer) return reply(404, "This question is not open any more.");
        answer(body.yes === true); // everything else means no
        return reply(200, "ok");
      }
      if (request.url !== "/api/chat" || typeof body.text !== "string" || typeof body.chat !== "string") return reply(400, "chat and text are missing.");

      const stop = new AbortController();
      response.on("close", () => stop.abort()); // the page stopped, was closed, or the answer is complete
      response.writeHead(200, { "Content-Type": "text/event-stream", "Cache-Control": "no-store" });
      const send = (event: AgentEvent) => response.write(`data: ${JSON.stringify(event)}\n\n`);
      const ask = (id: string) => new Promise<boolean>((resolve, reject) => {
        const finish = () => { waiting.delete(id); stop.signal.removeEventListener("abort", cancel); };
        const cancel = () => { finish(); reject(new Error("stopped")); };
        waiting.set(id, (yes) => { finish(); resolve(yes); });
        stop.signal.addEventListener("abort", cancel);
      });
      const history = chats.get(body.chat) ?? [];
      chats.set(body.chat, history);
      history.push({ role: "user", content: body.text });
      try {
        for await (const event of runAgent(model, history, { tools, signal: stop.signal, ask })) send(event);
      } catch (error) {
        if (!stop.signal.aborted) { console.error(error); send({ type: "error", message: explain(error) }); }
      }
      response.end();
    } catch (error) {
      console.error(error);
      if (response.headersSent) response.end(); else reply(500, "Something went wrong in the app.");
    }
  });
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const { LLM_BASE = "http://localhost:8000/v1", LLM_KEY = "", LLM_MODEL = "", PORT = "3000" } = process.env;
  if (!LLM_MODEL) { console.error("Set LLM_MODEL to the name of your model."); process.exit(1); }
  // 127.0.0.1: only this computer. For other devices you need a login first (Lesson 45).
  createApp({ base: LLM_BASE.replace(/\/$/, ""), key: LLM_KEY, name: LLM_MODEL }, makeTools().tools)
    .listen(Number(PORT), "127.0.0.1", () => console.log(`Open http://localhost:${PORT}`));
}
