/**
 * The classic interview question. Use only React (no TanStack Query) so you feel the race conditions.
 * - An input labelled "Search". Wait 300 ms after the last keystroke, then call search(query, signal) with trimmed text.
 * - Blank input: no request, nothing shown.
 * - While waiting for a response: role="status" with "Loading".
 * - Results: <ul> of <li>. No results: "No matches". Failure: role="alert" with "Something went wrong".
 * - A new query aborts the previous request, and an old response must never replace a newer one.
 */
export type Search = (query: string, signal: AbortSignal) => Promise<string[]>;

export function Autocomplete(props: { search: Search }) {
  return null;
}
