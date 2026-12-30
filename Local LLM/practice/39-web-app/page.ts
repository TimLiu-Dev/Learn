// The page. State goes into reduce(), and draw() shows it. Text of the model is only ever text, never HTML.
import { EMPTY, readEvents, reduce, type Action, type AgentEvent } from "./shared.ts";

const find = <T extends HTMLElement>(selector: string) => document.querySelector<T>(selector)!;
const form = find<HTMLFormElement>("form"), input = find<HTMLInputElement>("#text"), list = find("#items");
const send = find<HTMLButtonElement>("#send"), stop = find<HTMLButtonElement>("#stop"), box = find("#question"), problem = find("#error");

const chat = crypto.randomUUID();
let state = EMPTY;
let request: AbortController | null = null;
const open = new Set<string>(); // steps that the person opened

function element(tag: string, className: string, text: string) {
  const node = document.createElement(tag);
  node.className = className;
  node.textContent = text; // textContent, not innerHTML: a tag inside the text stays visible text
  return node;
}

function dispatch(action: Action) { state = reduce(state, action); draw(); }

function draw() {
  list.replaceChildren(...state.items.map((item) => {
    if (item.kind !== "step") return element("p", item.kind, item.text);
    const details = element("details", `step ${item.status}`, "");
    details.append(element("summary", "", `${item.name}(${item.input}) · ${item.status}`), element("pre", "", item.result || "no result yet"));
    details.toggleAttribute("open", open.has(item.id));
    details.addEventListener("toggle", () => { if (details.hasAttribute("open")) open.add(item.id); else open.delete(item.id); });
    return details;
  }));
  send.hidden = state.busy;
  stop.hidden = !state.busy;
  box.hidden = !state.question;
  find("#question-text").textContent = state.question?.text ?? "";
  problem.textContent = state.error ?? "";
  (state.question ? box : list.lastElementChild)?.scrollIntoView({ block: "end" });
}

const post = (path: string, body: unknown, signal?: AbortSignal) =>
  fetch(path, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body), signal });

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  const text = input.value.trim();
  if (!text || state.busy) return;
  input.value = "";
  dispatch({ type: "send", text });
  const mine = (request = new AbortController());
  try {
    const response = await post("/api/chat", { chat, text }, mine.signal);
    if (!response.ok) return dispatch({ type: "error", message: await response.text() }); // the server writes sentences
    if (!response.body) throw new Error("no body");
    for await (const data of readEvents(response.body)) if (!mine.signal.aborted) dispatch(JSON.parse(data) as AgentEvent);
    if (state.busy && !mine.signal.aborted) throw new Error("no end"); // the stream ended without done or error
  } catch {
    if (!mine.signal.aborted) dispatch({ type: "error", message: "The app does not answer. Is it still running in the terminal?" });
  }
});

stop.addEventListener("click", () => { request?.abort(); dispatch({ type: "stopped" }); });

for (const button of box.querySelectorAll("button")) {
  button.addEventListener("click", async () => {
    const id = state.question?.id;
    box.hidden = true; // no second click
    const response = await post("/api/answer", { id, yes: button.value === "yes" }).catch(() => null);
    if (!response?.ok) dispatch({ type: "error", message: "The answer did not arrive. Please send your message again." });
  });
}

draw();
