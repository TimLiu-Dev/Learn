// Calculator: memory for the KV cache.   <section class="sim kv-sim"></section>
// `grows` is bytes per token at 16 bit, counted in the cache files of oMLX 0.8.7 on 2026-12-28.
// `window` is the part of the sliding-window layers (it stops growing after 1,024 tokens). `fixed` is the state of the linear layers.
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const LIMIT = 115.4;
  const SIZES = [1000, 8000, 32000, 60000, 100000, 131072, 200000, 262144, 500000, 1048576];
  const models = [
    { name: "Gemma 4 31B, 8-bit", file: 33.8, grows: 81920, window: 819200, fixed: 0, max: 262144, why: "10 layers with full attention, 50 with a sliding window. All key and value heads are large." },
    { name: "Qwen4-35B-A3B, 8-bit", file: 62.1, grows: 23160, window: 0, fixed: 64.5e6, max: 1048576, why: "10 layers with full attention, 30 with linear attention. Only 2 key and value heads." },
    { name: "Mistral 5 Nano, 4-bit", file: 58.4, grows: 10240, window: 0, fixed: 28.4e6, max: 1048576, why: "8 layers with full attention, 32 with linear attention. Only 1 key and value head." },
    { name: "Inkling 2 Mini, 4-bit", file: 16.8, grows: 32768, window: 163840, fixed: 3.8e6, max: 1048576, why: "4 layers with full attention, but 2 of them run three times: 8 caches. 20 layers with a sliding window." },
    { name: "Hermes 4 70B, 4-bit (2025, full attention only)", file: 39.7, grows: 327680, window: 0, fixed: 0, max: 131072, why: "80 layers, and every one has full attention with 8 key and value heads." },
  ];
  document.querySelectorAll(".kv-sim").forEach((section) => {
    const model = el("select", {}, ...models.map(({ name }, i) => el("option", { value: i, textContent: name })));
    const tokens = el("input", { type: "range", min: 0, max: SIZES.length - 1, value: 4 });
    const chats = el("input", { type: "range", min: 1, max: 16, value: 1 });
    const bits = el("select", {}, ...[16, 8, 4].map((b) => el("option", { value: b, textContent: `${b} bits per number` })));
    const [tokensText, chatsText, out] = [el("span"), el("span"), el("div", { ariaLive: "polite" })];
    const draw = () => {
      const m = models[model.value];
      const n = Math.min(m.max, SIZES[tokens.value]);
      const small = bits.value / 16;
      const one = (m.grows * small * n + m.window * Math.min(n, 1024) + m.fixed) / 1e9;
      const cache = one * chats.value;
      const need = m.file + cache;
      tokensText.textContent = `Tokens in each conversation: ${n.toLocaleString("en-US")}${n === m.max ? " (the maximum of this model)" : ""}`;
      chatsText.textContent = `Conversations at the same time: ${chats.value}`;
      const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      out.replaceChildren(
        el("div", { className: "bar", style: "display:flex" }, el("i", { style: `width:${(m.file / Math.max(need, LIMIT)) * 100}%;opacity:.45` }), el("i", { className: need > LIMIT ? "over" : "", style: `width:${(cache / Math.max(need, LIMIT)) * 100}%` })),
        el("p", { className: "small", textContent: `${need <= LIMIT ? "Fits" : "Does not fit"}: ${m.file} GB model (left) + ${cache.toFixed(1)} GB cache (right) = ${need.toFixed(1)} of ${LIMIT} GB.` }),
        el("div", { className: "readout" }, box(`${(m.grows * small / 1000).toFixed(1)} KB`, "for every new token"), box(`${one.toFixed(2)} GB`, "for one conversation"), box(`${Math.max(0, Math.floor((LIMIT - m.file) / one))}`, "conversations of this size fit")),
        el("p", { className: "small", textContent: m.why }));
    };
    [model, tokens, chats, bits].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, "Model", model), el("label", {}, "Numbers in the cache", bits), el("label", {}, tokensText, tokens), el("label", {}, chatsText, chats)), out);
    draw();
  });
});
