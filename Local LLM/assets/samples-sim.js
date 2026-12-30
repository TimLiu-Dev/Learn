// Two models, a small test, 2,000 repeated experiments: how often does the weaker model win?   <section class="sim samples-sim"></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const wilson = (p, n, z = 1.96) => {
    const middle = (p + (z * z) / (2 * n)) / (1 + (z * z) / n), half = (z * Math.sqrt((p * (1 - p)) / n + (z * z) / (4 * n * n))) / (1 + (z * z) / n);
    return [middle - half, middle + half];
  };
  // Exact sign test, two sides.
  const signTest = (a, b) => {
    const n = a + b;
    let term = 0.5 ** n, tail = 0;
    for (let k = 0; k <= Math.min(a, b); k++) { tail += term; term = (term * (n - k)) / (k + 1); }
    return Math.min(1, 2 * tail);
  };
  const random = (seed) => () => { seed = (seed + 0x6d2b79f5) | 0; let t = Math.imul(seed ^ (seed >>> 15), 1 | seed); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
  const ROUNDS = 2000;
  document.querySelectorAll(".samples-sim").forEach((section) => {
    const field = (label, min, max, value, step = 1) => {
      const input = el("input", { type: "range", min, max, value, step }), text = el("span");
      return { input, node: el("label", {}, text, input), show: (suffix = "") => { text.textContent = `${label}: ${input.value}${suffix}`; }, get value() { return Number(input.value); } };
    };
    const n = field("Cases in your test", 10, 700, 40, 10), a = field("True pass rate of model A", 5, 95, 80, 5), b = field("True pass rate of model B", 5, 95, 70, 5);
    const out = el("div", { ariaLive: "polite" });
    const draw = () => {
      n.show(); a.show("%"); b.show("%");
      const [cases, pa, pb, next] = [n.value, a.value / 100, b.value / 100, random(7)];
      let up = 0, same = 0, down = 0, proven = 0;
      for (let r = 0; r < ROUNDS; r++) {
        let onlyA = 0, onlyB = 0;
        for (let i = 0; i < cases; i++) {
          // Half of the cases are equally easy or hard for both models. The other half depends on luck.
          const u = next(), shared = next() < 0.5;
          const passA = u < pa, passB = (shared ? u : next()) < pb;
          if (passA && !passB) onlyA++; else if (passB && !passA) onlyB++;
        }
        if (onlyA > onlyB) up++; else if (onlyA < onlyB) down++; else same++;
        if (signTest(onlyA, onlyB) < 0.05) proven++;
      }
      const share = (x) => `${((x / ROUNDS) * 100).toFixed(x && x < ROUNDS / 100 ? 1 : 0)}%`;
      const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      const [low, high] = wilson(pa, cases);
      out.replaceChildren(el("div", { className: "readout" }, box(share(up), "A has the higher score"), box(share(same), "same score"), box(share(down), "B has the higher score"), box(share(proven), "the test shows a clear difference")),
        el("p", { className: "small", textContent: `If A scores exactly ${a.value}% on ${cases} cases, its true rate is probably between ${(low * 100).toFixed(0)}% and ${(high * 100).toFixed(0)}%. The simulation repeats your complete test ${ROUNDS.toLocaleString("en")} times with new cases.` }));
    };
    [n, a, b].forEach((f) => f.input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, n.node, a.node, b.node), out);
    draw();
  });
});
