// Lesson 8: shows the pieces of a text and the complete prompt, from the learner's own server.
// Mount: <section class="sim tokens-live">. Needs live-model.js.
document.addEventListener("DOMContentLoaded", () => {
  const section = document.querySelector(".tokens-live");
  if (!section) return;
  const { el } = window.courseTools;
  const text = el("textarea", { className: "prompt", value: "Xin chào! fun onCreate(state: Bundle?) 2026-12-28 🙂", ariaLabel: "Text" });
  section.append(el("label", { className: "small" }, "Text of the user message", text));
  const live = window.liveModel.panel(section);
  live.run.textContent = "Show the tokens";
  const pieces = el("p"), facts = el("p", { className: "small" }), prompt = el("pre", { hidden: true });
  section.append(pieces, facts, prompt);

  // Tokenizers of this family write every byte as one visible character. This table goes back to bytes.
  const bytes = new Map();
  for (let b = 0, extra = 256; b < 256; b++) bytes.set(String.fromCharCode((b > 32 && b < 127) || (b > 160 && b !== 173) ? b : extra++), b);
  const readable = (token) => {
    const all = [...token].map((c) => bytes.get(c));
    return all.includes(undefined) ? token : new TextDecoder().decode(new Uint8Array(all)).replaceAll("\n", "⏎").replaceAll(" ", "·");
  };

  live.onRun(async () => {
    live.say("Asking the server. The first request also loads the model.");
    const messages = [{ role: "user", content: text.value }];
    const alone = await live.post("/tokenize", { prompt: text.value, add_special_tokens: false, return_token_strs: true });
    const chat = await live.post("/tokenize", { messages });
    const full = await live.post("/detokenize", { tokens: chat.tokens });
    pieces.replaceChildren(...alone.token_strs.flatMap((token) => [el("code", { textContent: readable(token) }), " "]));
    facts.textContent = `Your text: ${text.value.length} characters, ${alone.count} tokens. The complete prompt: ${chat.count} tokens. A dot is a space, ⏎ is a new line, � is a part of a letter.`;
    prompt.textContent = full.prompt;
    prompt.hidden = false;
    live.say("Finished. Below the pieces you see the exact text that the model receives.");
  });
});
