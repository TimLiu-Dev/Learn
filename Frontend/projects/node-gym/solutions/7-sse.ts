import Fastify, { type FastifyInstance } from "fastify";

interface Message {
  id: number;
  data: unknown;
}

export interface Feed {
  publish(data: unknown): number;
  subscriberCount(): number;
  subscribe(listener: (message: Message) => void): () => void;
  /** Messages after `lastId`. `complete` is false when some of them are no longer in the history. */
  since(lastId: number): { complete: boolean; messages: Message[] };
}

export function createFeed({ maxHistory }: { maxHistory: number }): Feed {
  const history: Message[] = [];
  const listeners = new Set<(message: Message) => void>();
  let lastId = 0;

  return {
    publish(data) {
      const message = { id: ++lastId, data };
      history.push(message);
      if (history.length > maxHistory) history.shift();
      for (const listener of listeners) listener(message);
      return message.id;
    },
    subscriberCount: () => listeners.size,
    subscribe(listener) {
      listeners.add(listener);
      return () => listeners.delete(listener);
    },
    since(id) {
      const messages = history.filter((m) => m.id > id);
      const oldestNeeded = id + 1;
      return { complete: oldestNeeded > lastId || messages[0]?.id === oldestNeeded, messages };
    },
  };
}

const format = (m: Message) => `id: ${m.id}\ndata: ${JSON.stringify(m.data)}\n\n`;

export function buildApp(feed: Feed, { heartbeatMs }: { heartbeatMs: number }): FastifyInstance {
  const app = Fastify({ forceCloseConnections: true }); // or app.close() would wait for open streams forever

  app.get("/events", (req, reply) => {
    reply.hijack(); // from here on we write to the raw response ourselves
    const res = reply.raw;
    res.writeHead(200, { "content-type": "text/event-stream", "cache-control": "no-cache" });
    res.flushHeaders();

    const header = req.headers["last-event-id"];
    if (typeof header === "string" && /^\d+$/.test(header)) {
      const { complete, messages } = feed.since(Number(header));
      if (!complete) res.write("event: reset\ndata: {}\n\n");
      for (const message of messages) res.write(format(message));
    }
    // No await between the replay and this line, so no message can slip in between.
    const unsubscribe = feed.subscribe((message) => res.write(format(message)));
    const heartbeat = setInterval(() => res.write(": ping\n\n"), heartbeatMs);

    res.on("close", () => {
      clearInterval(heartbeat);
      unsubscribe();
    });
  });

  return app;
}
