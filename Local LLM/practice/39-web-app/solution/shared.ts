// Used on both sides: the server reads the stream of the model with it, the browser reads the stream of the server.
// Only syntax that can be removed: Node deletes the types and runs the rest.

/** Everything that the server can tell the page. */
export type AgentEvent =
  | { type: "text"; text: string }
  | { type: "step"; id: string; name: string; input: string }
  | { type: "result"; id: string; ok: boolean; text: string }
  | { type: "approval"; id: string; question: string }
  | { type: "done" }
  | { type: "error"; message: string };

export type StepStatus = "running" | "ok" | "failed" | "stopped";
export type Item =
  | { kind: "user" | "assistant"; text: string }
  | { kind: "step"; id: string; name: string; input: string; status: StepStatus; result: string };

export type ChatState = { items: Item[]; busy: boolean; question: { id: string; text: string } | null; error: string | null };

/** What the person does, and what the server says. Both change the state in the same way. */
export type Action = AgentEvent | { type: "send"; text: string } | { type: "stopped" };

export const EMPTY: ChatState = { items: [], busy: false, question: null, error: null };

/** Server-sent events that arrive in broken pieces. push() returns the data of all events that are complete now. */
export class EventParser {
  rest = "";
  data: string[] = [];

  push(piece: string): string[] {
    const lines = (this.rest + piece).split("\n");
    this.rest = lines.pop() ?? ""; // the last line has no line break yet
    const events: string[] = [];
    for (const raw of lines) {
      const line = raw.endsWith("\r") ? raw.slice(0, -1) : raw;
      if (line === "") {
        if (this.data.length) events.push(this.data.join("\n"));
        this.data = [];
      } else if (line.startsWith("data:")) {
        this.data.push(line.slice(line[5] === " " ? 6 : 5));
      }
    }
    return events;
  }
}

/** The events of a response body. The bytes can break in the middle of a letter, so the decoder needs { stream: true }. */
export async function* readEvents(body: ReadableStream<Uint8Array>): AsyncGenerator<string> {
  const reader = body.getReader(), decoder = new TextDecoder(), parser = new EventParser();
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) return;
      yield* parser.push(decoder.decode(value, { stream: true }));
    }
  } finally {
    await reader.cancel().catch(() => {}); // also when the caller stops reading early
  }
}

/** Old state + action = new state. No network, no page: this is why it is easy to test. */
export function reduce(state: ChatState, action: Action): ChatState {
  if (action.type === "send") return { items: [...state.items, { kind: "user", text: action.text }], busy: true, question: null, error: null };
  if (!state.busy) return state; // a late piece after the stop
  const end = (error: string | null): ChatState => ({
    items: state.items.map((item) => (item.kind === "step" && item.status === "running" ? { ...item, status: "stopped" } : item)),
    busy: false, question: null, error,
  });
  switch (action.type) {
    case "text": {
      const last = state.items.at(-1);
      return last?.kind === "assistant"
        ? { ...state, items: [...state.items.slice(0, -1), { ...last, text: last.text + action.text }] }
        : { ...state, items: [...state.items, { kind: "assistant", text: action.text }] };
    }
    case "step":
      return { ...state, items: [...state.items, { kind: "step", id: action.id, name: action.name, input: action.input, status: "running", result: "" }] };
    case "result":
      return { ...state, question: null, items: state.items.map((item) =>
        item.kind === "step" && item.id === action.id ? { ...item, status: action.ok ? "ok" : "failed", result: action.text } : item) };
    case "approval": return { ...state, question: { id: action.id, text: action.question } };
    case "error": return end(action.message);
    case "done":
    case "stopped": return end(null);
  }
}
