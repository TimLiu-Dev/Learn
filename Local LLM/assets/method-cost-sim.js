// When does a trained small model pay for itself?   <section class="sim method-cost-sim"></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  document.querySelectorAll(".method-cost-sim").forEach((section) => {
    const fields = [
      ["requests", "Requests per day", 100, 200000, 100, 5000, (v) => v.toLocaleString("en")],
      ["big", "Large model: GPU seconds per request", 0.1, 10, 0.1, 1.5, (v) => `${v.toFixed(1)} s`],
      ["small", "Trained small model: GPU seconds per request", 0.05, 10, 0.05, 0.2, (v) => `${v.toFixed(2)} s`],
      ["gpu", "Price of one GPU hour", 0.1, 8, 0.1, 2.5, (v) => `$${v.toFixed(2)}`],
      ["build", "Work before the first release", 5, 300, 5, 60, (v) => `${v} hours`],
      ["repair", "Work to keep it good, per month", 0, 40, 1, 4, (v) => `${v} hours`],
      ["wage", "Price of one work hour", 10, 150, 5, 60, (v) => `$${v}`],
    ];
    const inputs = {}, texts = {};
    const labels = fields.map(([id, name, min, max, step, value]) => {
      inputs[id] = el("input", { type: "range", min, max, step, value });
      texts[id] = el("span");
      inputs[id].addEventListener("input", () => draw());
      return el("label", {}, texts[id], inputs[id]);
    });
    const out = el("div", { ariaLive: "polite" });
    const money = (v) => `$${Math.round(v).toLocaleString("en")}`;
    const draw = () => {
      const v = {};
      for (const [id, name, , , , , show] of fields) { v[id] = Number(inputs[id].value); texts[id].textContent = `${name}: ${show(v[id])}`; }
      const monthly = (seconds) => (v.requests * 30 * seconds * v.gpu) / 3600;
      const saved = monthly(v.big) - monthly(v.small) - v.repair * v.wage;
      const start = v.build * v.wage;
      const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      out.replaceChildren(
        el("div", { className: "readout" }, box(money(monthly(v.big)), "large model, GPU per month"), box(money(monthly(v.small)), "small model, GPU per month"),
          box(money(v.repair * v.wage), "repair work per month"), box(money(start), "work before the release")),
        el("p", { textContent: saved <= 0 ? "Training never pays for itself here: the repair work costs more than the GPU time that you save."
          : `Training pays for itself after ${(start / saved).toFixed(1)} months.` }));
    };
    section.append(el("div", { className: "fields" }, ...labels), out);
    draw();
  });
});
