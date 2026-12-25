// M8: turn server events into what the screen shows. A pure function, like a reducer in an Android ViewModel.

export type Source = { chunk_id: string; section: string };

export type CopilotEvent =
  | { type: "sources"; sources: Source[] }
  | { type: "answer"; status: "answered" | "abstained"; answer: string; citations: string[] }
  | { type: "error"; message: string }
  | { type: "done" };

export type Chat = {
  phase: "idle" | "searching" | "writing" | "answered" | "abstained" | "failed";
  sources: Source[]; // everything that was found, then only what the answer cites
  text: string;
};

export const emptyChat: Chat = { phase: "idle", sources: [], text: "" };

/**
 * - "started": back to an empty chat in the phase "searching"
 * - sources:   phase "writing", keep the sources
 * - answer:    the phase is the event's status, the text is the answer, and only cited sources stay
 * - error:     phase "failed" with the message, no sources
 * - done:      when no answer or error came before it, the phase is "failed". Otherwise nothing changes.
 */
export function updateChat(chat: Chat, event: CopilotEvent | { type: "started" }): Chat {
  // TODO M8
  throw new Error("TODO M8");
}
