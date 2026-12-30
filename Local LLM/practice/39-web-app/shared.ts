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
  // TODO 1: copy your parser from Lab 1. This one works only while every piece holds complete events.
  push(piece: string): string[] {
    return piece.split("\n\n").filter((event) => event.startsWith("data: ")).map((event) => event.slice(6));
  }
}

/** The events of a response body. TODO 2: the bytes can break in the middle of a letter. */
export async function* readEvents(body: ReadableStream<Uint8Array>): AsyncGenerator<string> {
  const reader = body.getReader(), decoder = new TextDecoder(), parser = new EventParser();
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) return;
      yield* parser.push(decoder.decode(value));
    }
  } finally {
    await reader.cancel().catch(() => {}); // also when the caller stops reading early
  }
}

/** Old state + action = new state. No network, no page: this is why it is easy to test. */
export function reduce(state: ChatState, action: Action): ChatState {
  if (action.type === "send") return { items: [...state.items, { kind: "user", text: action.text }], busy: true, question: null, error: null };
  // TODO 3: copy your function from Lab 2 and add the types. Here, every piece becomes its own line, and steps are missing.
  switch (action.type) {
    case "text": return { ...state, items: [...state.items, { kind: "assistant", text: action.text }] };
    case "error": return { ...state, busy: false, error: action.message };
    case "done": return { ...state, busy: false };
    default: return state;
  }
}
