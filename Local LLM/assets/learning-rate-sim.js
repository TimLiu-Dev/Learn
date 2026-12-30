// Gradient descent on one weight, with a learning rate that you choose.   <section class="sim learning-rate-sim"></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  document.querySelectorAll(".learning-rate-sim").forEach((section) => {
    const BEST = 3, START = -1;
    const rate = el("input", { type: "range", min: 0.01, max: 1.1, step: 0.01, value: 0.05 });
    const text = el("span");
    const out = el("div", { ariaLive: "polite" });
    const draw = () => {
      const lr = Number(rate.value);
      text.textContent = `Learning rate: ${lr.toFixed(2)}`;
      let w = START;
      const steps = [];
      for (let i = 0; i <= 12; i++) {
        steps.push({ w, loss: (w - BEST) ** 2 });
        w -= lr * 2 * (w - BEST);
      }
      const last = steps.at(-1);
      const word = lr > 1 ? "Too high. Every step jumps over the best value and lands farther away. In real training the loss explodes."
        : lr === 1 ? "Exactly on the edge: it jumps from one side to the other and never improves."
        : lr > 0.5 ? "High. It jumps over the best value, but every jump is smaller. With real, noisy data this is risky."
        : last.loss > 0.5 ? "Too low for 12 steps. It moves in the right direction, but it needs many more steps."
        : "Good. The weight arrives in a few steps.";
      out.replaceChildren(
        el("div", { className: "table" }, el("table", {}, el("thead", {}, el("tr", {}, ...["Step", "Weight", "Loss", ""].map((t, i) => el("th", { textContent: t, className: i && i < 3 ? "n" : "" })))),
          el("tbody", {}, ...steps.filter((_, i) => i < 5 || i % 4 === 0).map((s) => el("tr", {}, el("td", { textContent: steps.indexOf(s) }), el("td", { className: "n", textContent: s.w.toFixed(2) }), el("td", { className: "n", textContent: s.loss.toFixed(2) }),
            el("td", { style: "width:45%" }, el("div", { className: "bar", style: "height:14px;margin:4px 0" }, el("i", { className: s.loss > 16 ? "over" : "", style: `width:${Math.min(100, (s.loss / 16) * 100)}%` }))))))),
        ),
        el("p", { textContent: word }));
    };
    rate.addEventListener("input", draw);
    section.append(el("div", { className: "fields" }, el("label", {}, text, rate)), out);
    draw();
  });
});
