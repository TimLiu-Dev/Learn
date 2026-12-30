// When does speculative decoding help?   <section class="sim spec-sim"></section>
// Time of one pass = data ÷ 614 GB/s + calculation for each token + a fixed rest. The fixed rest makes one token per pass
// equal to the speed that was measured on 2026-12-28 without speculative decoding (116.7 and 14.8 tokens/s).
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const models = [
    { name: "Qwen4-35B-A3B, 8-bit (mixture of experts)", always: 2.44, experts: 34.23, used: 8 / 256, calc: 1 / 3, alone: 1000 / 116.7 },
    { name: "Gemma 4 31B, 8-bit (dense)", always: 32.62, experts: 0, used: 0, calc: 1.64, alone: 1000 / 14.8 },
  ];
  const DRAFT = 0.55; // milliseconds for one guess, about the value in the oMLX log for Qwen4
  const pass = (m, tokens) => {
    const data = (n) => ((m.always + m.experts * (1 - (1 - m.used) ** n)) / 614) * 1000;
    return data(tokens) + m.calc * tokens + (m.alone - data(1) - m.calc);
  };
  document.querySelectorAll(".spec-sim").forEach((section) => {
    const model = el("select", {}, ...models.map(({ name }, i) => el("option", { value: i, textContent: name })));
    const accept = el("input", { type: "range", min: 10, max: 95, step: 5, value: 75 });
    const users = el("select", {}, ...[1, 2, 4, 8, 16].map((n) => el("option", { value: n, textContent: n })));
    const [text, out] = [el("span"), el("div", { ariaLive: "polite" })];
    const draw = () => {
      const [m, p, b] = [models[model.value], accept.value / 100, Number(users.value)];
      text.textContent = `A guess is right with a chance of ${accept.value}%`;
      const rows = Array.from({ length: 9 }, (_, k) => {
        const tokens = (1 - p ** (k + 1)) / (1 - p);
        const ms = pass(m, b * (k + 1)) + b * k * DRAFT;
        return { k, tokens, ms, speed: (tokens * 1000) / ms };
      });
      const best = rows.reduce((a, r) => (r.speed > a.speed ? r : a));
      const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      out.replaceChildren(
        el("div", { className: "readout" }, box(best.k ? `${best.k}` : "none", "best number of guesses"), box(best.tokens.toFixed(2), "tokens per pass"), box(`${best.ms.toFixed(1)} ms`, `per pass, instead of ${rows[0].ms.toFixed(1)}`), box(`${(best.speed / rows[0].speed).toFixed(2)}×`, "faster than without guesses")),
        el("div", { className: "bars" }, ...rows.flatMap((r) => [
          el("p", { style: "margin:8px 0 2px" }, el("strong", { textContent: r.k === 0 ? "No guesses" : `${r.k} guess${r.k > 1 ? "es" : ""}` }), el("span", { textContent: `${r.tokens.toFixed(2)} tokens in ${r.ms.toFixed(1)} ms: ${r.speed.toFixed(0)} tokens/s${b > 1 ? " for each request" : ""}` })),
          el("div", { style: "height:14px" }, el("i", { className: r === best ? "" : "dense", style: `width:${(r.speed / best.speed) * 100}%` }))])));
    };
    [model, accept, users].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, "Model", model), el("label", {}, "Requests at the same time", users), el("label", {}, text, accept)), out);
    draw();
  });
});
