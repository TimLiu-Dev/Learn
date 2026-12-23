import { useEffect, useState } from "react";

export type Search = (query: string, signal: AbortSignal) => Promise<string[]>;

type State =
  | { status: "idle" }
  | { status: "loading" }
  | { status: "error" }
  | { status: "ready"; items: string[] };

export function Autocomplete({ search }: { search: Search }) {
  const [text, setText] = useState("");
  const [state, setState] = useState<State>({ status: "idle" });
  const query = text.trim();

  useEffect(() => {
    if (!query) return;
    const controller = new AbortController();
    const timer = setTimeout(async () => {
      setState({ status: "loading" });
      try {
        const items = await search(query, controller.signal);
        // Check the signal: a search function may ignore abort and still resolve late.
        if (!controller.signal.aborted) setState({ status: "ready", items });
      } catch {
        if (!controller.signal.aborted) setState({ status: "error" });
      }
    }, 300);
    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [query, search]);

  function onChange(next: string) {
    setText(next);
    if (next.trim() !== query) setState({ status: "idle" });
  }

  return (
    <div>
      <label>
        Search <input type="search" value={text} onChange={(e) => onChange(e.target.value)} />
      </label>
      {state.status === "loading" && <p role="status">Loading</p>}
      {state.status === "error" && <p role="alert">Something went wrong</p>}
      {state.status === "ready" && state.items.length === 0 && <p>No matches</p>}
      {state.status === "ready" && state.items.length > 0 && (
        <ul>{state.items.map((item) => <li key={item}>{item}</li>)}</ul>
      )}
    </div>
  );
}
