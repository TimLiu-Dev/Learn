import { describe, expect, test } from "vitest";
import { type Chat, type CopilotEvent, emptyChat, updateChat } from "./chat";
import { readEvents } from "./sse";

const events: CopilotEvent[] = [
  { type: "sources", sources: [{ chunk_id: "a#1", section: "A" }, { chunk_id: "b#1", section: "B" }] },
  { type: "answer", status: "answered", answer: "Café: 14 days", citations: ["b#1"] },
  { type: "done" },
];
const bytes = new TextEncoder().encode(events.map((event) => `data: ${JSON.stringify(event)}\n\n`).join(""));

function stream(chunkSize: number, onCancel?: () => void): ReadableStream<Uint8Array> {
  let position = 0;
  return new ReadableStream({
    pull(controller) {
      if (position >= bytes.length) return controller.close();
      controller.enqueue(bytes.slice(position, position + chunkSize));
      position += chunkSize;
    },
    cancel: onCancel,
  });
}

describe("readEvents", () => {
  test.each([1, 2, 7, 50, 10_000])("gives the same events in pieces of %i bytes", async (size) => {
    const seen: CopilotEvent[] = [];
    for await (const event of readEvents<CopilotEvent>(stream(size))) seen.push(event);
    expect(seen).toEqual(events);
  });

  test("stops the request when the reader stops early", async () => {
    let cancelled = false;
    for await (const _ of readEvents(stream(10, () => (cancelled = true)))) break;
    expect(cancelled).toBe(true);
  });
});

describe("updateChat", () => {
  const run = (list: CopilotEvent[], start: Chat = emptyChat) =>
    list.reduce(updateChat, updateChat(start, { type: "started" }));

  test("shows the answer and only the cited sources", () => {
    expect(run(events)).toEqual({ phase: "answered", text: "Café: 14 days", sources: [{ chunk_id: "b#1", section: "B" }] });
  });

  test("a new question clears the old answer", () => {
    expect(run([], run(events))).toEqual({ phase: "searching", sources: [], text: "" });
  });

  test("an abstention is not shown as an answer", () => {
    expect(run([{ type: "answer", status: "abstained", answer: "Not found.", citations: [] }]).phase).toBe("abstained");
  });

  test("an error stays visible after done", () => {
    const chat = run([events[0]!, { type: "error", message: "Try again." }, { type: "done" }]);
    expect(chat).toEqual({ phase: "failed", text: "Try again.", sources: [] });
  });

  test("a stream that ends too early is a failure", () => {
    expect(run([events[0]!, { type: "done" }]).phase).toBe("failed");
  });
});
