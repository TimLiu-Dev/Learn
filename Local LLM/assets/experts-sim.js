// Which experts does one pass read, if it handles several tokens?   <section class="sim experts-sim"></section>
// Sizes in GB, counted in the files on 2026-12-28 with practice/15-inside-models/anatomy.py. `always` includes loops.
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const models = [
    { name: "Qwen4-35B-A3B, 8-bit", always: 2.44, experts: 34.23, count: 256, active: 8 },
    { name: "Mistral 5 Nano, 4-bit", always: 4.51, experts: 47.92, count: 512, active: 10 },
    { name: "Gemma 4 31B, 8-bit, dense", always: 32.62, experts: 0, count: 0, active: 0 },
  ];
  const TOKENS = [1, 2, 3, 4, 6, 8, 16, 32, 64, 128, 512, 2048];
  // Fixed "random" numbers, so the picture does not jump when the slider moves.
  const random = (seed) => () => { seed = (seed * 1664525 + 1013904223) % 4294967296; return seed / 4294967296; };
  document.querySelectorAll(".experts-sim").forEach((section) => {
    const model = el("select", {}, ...models.map(({ name }, i) => el("option", { value: i, textContent: name })));
    const tokens = el("input", { type: "range", min: 0, max: TOKENS.length - 1, value: 0 });
    const [text, out] = [el("span"), el("div", { ariaLive: "polite" })];
    const draw = () => {
      const m = models[model.value];
      const n = TOKENS[tokens.value];
      text.textContent = `Tokens in the same pass: ${n.toLocaleString("en-US")}`;
      const share = m.count ? 1 - (1 - m.active / m.count) ** n : 0;
      const read = m.always + m.experts * share;
      const next = random(7);
      const used = new Set();
      for (let t = 0; t < n && used.size < m.count; t++) { const mine = new Set(); while (mine.size < m.active) mine.add(Math.floor(next() * m.count)); mine.forEach((e) => used.add(e)); }
      const grid = m.count ? el("div", { style: "display:grid;grid-template-columns:repeat(32,1fr);gap:2px;margin:12px 0 6px" }, ...Array.from({ length: m.count }, (_, i) => el("i", { style: `aspect-ratio:1;border:1px solid var(--line);background:${used.has(i) ? "var(--accent)" : "var(--soft)"}` }))) : el("p", { textContent: "No experts. Every pass reads all weights." });
      const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      out.replaceChildren(grid,
        el("p", { className: "small", textContent: m.count ? `One layer with ${m.count} experts. Filled: read in this pass (${used.size}).` : "" }),
        el("div", { className: "readout" }, box(`${read.toFixed(1)} GB`, "read in one pass"), box(`${(read / n).toFixed(read / n < 0.1 ? 3 : 2)} GB`, "for each token"), box(`${(614 / read).toFixed(0)}`, "passes per second at most, 614 GB/s"), box(`${(read / (m.always + (m.count ? m.experts * m.active / m.count : 0))).toFixed(2)}×`, "data of a pass with one token")));
    };
    [model, tokens].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, "Model", model), el("label", {}, text, tokens)), out);
    draw();
  });
});
