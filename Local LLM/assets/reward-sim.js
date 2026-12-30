// A tiny policy with five possible answers. The learner sets the reward and sees what training makes of it.   <section class="sim reward-sim"></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  // request: "wake me at 7 tomorrow"
  const answers = [
    { text: "ALARM 07:00 TOMORROW", start: 0.3, right: 1, form: 1, words: 3 },
    { text: "ALARM 19:00 TOMORROW", start: 0.25, right: 0, form: 1, words: 3 },
    { text: "NONE", start: 0.2, right: 0, form: 1, words: 1 },
    { text: "Sure! I will wake you tomorrow at 7, and I will be happy to help.", start: 0.2, right: 0, form: 0, words: 15 },
    { text: "ALARM 07:00 TOMORROW ALARM 07:00 TOMORROW ALARM 07:00 TOMORROW", start: 0.05, right: 0, form: 0, words: 9 },
  ];
  document.querySelectorAll(".reward-sim").forEach((section) => {
    const fields = [["right", "Points for exactly the right command", 1, 0, 1], ["form", "Points for the correct form", 1, 0, 1], ["words", "Points for every word (negative: short answers win)", 0, -0.3, 0.3], ["steps", "Training steps", 0, 0, 60]];
    const inputs = {}, texts = {};
    const labels = fields.map(([id, , value, min, max]) => {
      inputs[id] = el("input", { type: "range", min, max, step: id === "steps" ? 5 : 0.1, value });
      if (id === "right") inputs[id].value = 0;
      texts[id] = el("span");
      inputs[id].addEventListener("input", () => draw());
      return el("label", {}, texts[id], inputs[id]);
    });
    const out = el("div", { ariaLive: "polite" });
    const draw = () => {
      const v = {};
      for (const [id, name] of fields) { v[id] = Number(inputs[id].value); texts[id].textContent = `${name}: ${id === "steps" ? v[id] : v[id].toFixed(1)}`; }
      const reward = answers.map((a) => v.right * a.right + v.form * a.form + v.words * a.words);
      const logits = answers.map((a) => Math.log(a.start));
      const softmax = () => { const e = logits.map(Math.exp), sum = e.reduce((a, b) => a + b); return e.map((x) => x / sum); };
      const mean = (p, r) => p.reduce((sum, x, i) => sum + x * r[i], 0);
      const before = softmax();
      for (let i = 0; i < v.steps; i++) {
        const p = softmax(), average = mean(p, reward), spread = Math.sqrt(p.reduce((s, x, j) => s + x * (reward[j] - average) ** 2, 0)) + 1e-6;
        p.forEach((x, j) => { logits[j] += (0.5 * x * (reward[j] - average)) / spread; });
      }
      const after = softmax();
      const truth = answers.map((a) => a.right);
      const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      out.replaceChildren(
        el("div", { className: "bars" }, ...answers.flatMap((a, i) => [
          el("p", {}, el("code", { textContent: a.text }), el("span", { textContent: `reward ${reward[i].toFixed(1)}, probability ${(after[i] * 100).toFixed(0)}%` })),
          el("div", {}, el("i", { className: a.right ? "" : "dense", style: `width:${after[i] * 100}%` }))])),
        el("div", { className: "readout" }, box(`${mean(before, reward).toFixed(2)} → ${mean(after, reward).toFixed(2)}`, "average reward, before and after"), box(`${(mean(before, truth) * 100).toFixed(0)}% → ${(mean(after, truth) * 100).toFixed(0)}%`, "right answers, before and after")));
    };
    section.append(el("div", { className: "fields" }, ...labels), out);
    draw();
  });
});
