// M8: read server-sent events from a fetch response.
// The browser's EventSource cannot send a POST body or an Authorization header, so we read the stream ourselves.

/**
 * Yield the parsed JSON of every "data: ..." event. Events end with a blank line ("\n\n").
 * The network cuts the bytes anywhere: in the middle of an event, or in the middle of one letter like "é".
 * Keep the unfinished rest until more bytes come, and decode with { stream: true }.
 * When the caller stops early, cancel the reader (try ... finally), so that the request stops too.
 */
export async function* readEvents<T>(body: ReadableStream<Uint8Array>): AsyncGenerator<T> {
  // >>> your part: M8
  const reader = body.getReader();
  const decoder = new TextDecoder();
  let rest = "";
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) return;
      const parts = (rest + decoder.decode(value, { stream: true })).split("\n\n");
      rest = parts.pop() ?? "";
      for (const part of parts) {
        if (part.startsWith("data: ")) yield JSON.parse(part.slice("data: ".length)) as T;
      }
    }
  } finally {
    await reader.cancel(); // when the caller stops early, stop the request too
  }
  // <<< end
}
