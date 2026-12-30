// EventParser and readEvents of Lesson 39. The types are removed, because this file goes to the browser without Node.

/** Server-sent events that arrive in broken pieces. push() returns the data of all events that are complete now. */
export class EventParser {
  rest = "";
  data = [];

  push(piece) {
    const lines = (this.rest + piece).split("\n");
    this.rest = lines.pop() ?? ""; // the last line has no line break yet
    const events = [];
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
export async function* readEvents(body) {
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
