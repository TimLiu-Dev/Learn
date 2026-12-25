// M8: read server-sent events from a fetch response.
// The browser's EventSource cannot send a POST body or an Authorization header, so we read the stream ourselves.

/**
 * Yield the parsed JSON of every "data: ..." event. Events end with a blank line ("\n\n").
 * The network cuts the bytes anywhere: in the middle of an event, or in the middle of one letter like "é".
 * Keep the unfinished rest until more bytes come, and decode with { stream: true }.
 * When the caller stops early, cancel the reader (try ... finally), so that the request stops too.
 */
export async function* readEvents<T>(body: ReadableStream<Uint8Array>): AsyncGenerator<T> {
  // TODO M8
  throw new Error("TODO M8");
}
