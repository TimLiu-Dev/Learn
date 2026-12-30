// An index is a weighted average. Move the weights and see the order change.   <section class="sim index-sim"></section>
// Three real scores from Artificial Analysis, read on 2026-12-28 (hosted models).
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const tests = ["Terminal-Bench 4.1", "FrontierCode 2.0", "Does not invent facts"];
  const rows = [
    ["Mistral 5 Nano", 33.8, 28.2, 82.4],
    ["Muse Glimmer 1.5", 34.8, 26.2, 66.1],
    ["Nanbeige4.3-33B", 29.3, 10.7, 81.8],
    ["Ling-3.2-air", 27.3, 8.1, 50.7],
    ["Qwen4-35B-A3B", 21.7, 16.1, 79.6],
    ["Inkling 2 Mini", 5.6, 15.1, 63.4],
  ];
  document.querySelectorAll(".index-sim").forEach((section) => {
    const sliders = [1, 1, 1].map(() => el("input", { type: "range", min: 0, max: 10, value: 5 }));
    const names = tests.map(() => el("span"));
    const out = el("div", { ariaLive: "polite" });
    const draw = () => {
      const weights = sliders.map((s) => Number(s.value));
      const sum = weights.reduce((a, b) => a + b, 0);
      names.forEach((name, i) => { name.textContent = `${tests[i]}: ${sum ? Math.round((weights[i] / sum) * 100) : 0}% of the index`; });
      if (!sum) { out.replaceChildren(el("p", { textContent: "Give at least one test a weight." })); return; }
      const list = rows.map(([name, ...scores]) => ({ name, scores, total: scores.reduce((a, s, i) => a + s * weights[i], 0) / sum })).sort((a, b) => b.total - a.total);
      out.replaceChildren(el("div", { className: "bars" }, ...list.flatMap(({ name, scores, total }, i) => [
        el("p", {}, el("strong", { textContent: `${i + 1}. ${name}` }), el("span", { textContent: `${total.toFixed(1)}  (${scores.join(" · ")})` })),
        el("div", {}, el("i", { style: `width:${total}%` }))])));
    };
    sliders.forEach((s) => s.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, ...sliders.map((s, i) => el("label", {}, names[i], s))), out);
    draw();
  });
});
