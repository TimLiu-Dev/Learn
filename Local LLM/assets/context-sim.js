// Simulator: how a context window fills while an agent works.   <section class="sim context-sim"></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const START = 1500; // system prompt, tools and task
  const TURNS = 24;
  const PLANS = { "Keep everything": "all", "Remove old results after every turn": "each", "Remove many at once when 75% full": "batch" };

  // One entry for each turn: total tokens in the prompt, tokens that are new for the cache, and if it fits.
  const run = (plan, result, limit) => {
    const own = 150; // the text of the model and its tool call
    const small = 40; // one line instead of the result
    let sizes = [], before = [], rows = [];
    for (let turn = 1; turn <= TURNS; turn++) {
      if (turn > 1) sizes.push(result);
      const total = () => START + sizes.reduce((sum, s) => sum + own + s, 0);
      const free = (goal) => { for (let i = 0; i < sizes.length - 2 && total() > goal; i++) sizes[i] = small; };
      if (plan === "each") free(0);
      if (plan === "batch" && total() > 0.75 * limit) free(0.4 * limit);
      let same = 0;
      while (same < before.length && before[same] === sizes[same]) same++;
      const cached = turn === 1 ? 0 : START + sizes.slice(0, same).reduce((sum, s) => sum + own + s, 0);
      rows.push({ total: total(), fresh: total() - cached, fits: total() <= limit });
      before = [...sizes];
      if (total() > limit) break;
    }
    return rows;
  };

  document.querySelectorAll(".context-sim").forEach((section) => {
    const plan = el("select", {}, ...Object.entries(PLANS).map(([name, value]) => el("option", { value, textContent: name })));
    const result = el("input", { type: "range", min: 200, max: 4000, step: 100, value: 1500 });
    const limit = el("select", {}, ...[8000, 16000, 32000, 64000].map((n) => el("option", { value: n, textContent: `${n / 1000}k tokens`, selected: n === 16000 })));
    const resultText = el("span");
    const out = el("div", { ariaLive: "polite" });
    const draw = () => {
      const max = Number(limit.value);
      const rows = run(plan.value, Number(result.value), max);
      const last = rows.at(-1);
      const sum = (key) => rows.reduce((total, row) => total + row[key], 0);
      resultText.textContent = `One tool result: ${result.value} tokens`;
      const height = (tokens) => `${Math.min(100, (tokens / max) * 100)}%`;
      const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      out.replaceChildren(
        el("div", { className: "columns", ariaHidden: "true" }, ...Array.from({ length: TURNS }, (_, i) => {
          const row = rows[i];
          return el("div", {}, row ? el("i", { className: row.fits ? "" : "over", style: `height:${height(row.total)}` }, el("b", { style: `height:${Math.min(100, (row.fresh / row.total) * 100)}%` })) : "");
        })),
        el("p", { className: "small", textContent: `One column is one turn. The full height is the window. Dark: tokens that the server must read again or for the first time. Light: tokens from the cache.` }),
        el("div", { className: "readout" },
          box(last.fits ? `${rows.length} turns` : `stops in turn ${rows.length}`, last.fits ? "all of them fit" : "the window is full"),
          box(Math.max(...rows.map((r) => Math.min(r.total, max))).toLocaleString("en"), "largest prompt, tokens"),
          box(sum("fresh").toLocaleString("en"), "tokens to read, with a perfect cache"),
          box(sum("total").toLocaleString("en"), "tokens to read, without a cache")));
    };
    [plan, result, limit].forEach((input) => input.addEventListener("input", draw));
    section.append(el("style", { textContent: ".columns{display:flex;gap:3px;height:170px;border-bottom:1px solid var(--muted);border-top:1px dashed var(--bad);margin:14px 0 6px}.columns>div{flex:1;display:flex;align-items:flex-end;min-width:0}.columns i{display:flex;align-items:flex-end;width:100%;background:color-mix(in srgb,var(--accent) 35%,transparent)}.columns b{display:block;width:100%;background:var(--accent)}.columns i.over,.columns i.over b{background:var(--bad)}" }),
      el("div", { className: "fields" }, el("label", {}, "Plan", plan), el("label", {}, "Window", limit), el("label", {}, resultText, result)), out);
    draw();
    section.contextRun = run;
  });
});
