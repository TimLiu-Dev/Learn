// Calculator: does a model fit on a machine, and how fast can it write?   <section class="sim fit-sim"></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const { machines, bits, roles } = window.FACTS;
  const models = Object.entries(window.FACTS.models).filter(([, m]) => m.stored).map(([id, m]) => ({ id, ...m }));
  const pick = (names, chosen) => el("select", {}, ...names.map((name, i) => el("option", { value: i, textContent: name, selected: i === chosen })));
  document.querySelectorAll(".fit-sim").forEach((section) => {
    const machine = pick(machines.map((m) => m.name), 0);
    const model = pick(models.map((m) => m.name), models.findIndex((m) => m.id === roles.fast));
    const level = pick(Object.keys(bits), 2);
    const reserve = el("input", { type: "range", min: 4, max: 60, value: 15 });
    const reserveText = el("span");
    const out = el("div", { ariaLive: "polite" });
    const draw = () => {
      const [m, x, name] = [machines[machine.value], models[model.value], Object.keys(bits)[level.value]];
      const file = (x.stored * bits[name]) / 8;
      const read = (x.active * bits[name]) / 8;
      const ceiling = m.bandwidth / read;
      const [low, high] = x.moe ? [0.35, 0.65] : [0.75, 0.85];
      const need = file + Number(reserve.value);
      const measured = m.id === "mac" && x.measured?.[name];
      reserveText.textContent = `Keep free for the conversation: ${reserve.value} GB`;
      const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      out.replaceChildren(
        el("div", { className: "bar" }, el("i", { className: need > m.limit ? "over" : "", style: `width:${Math.min(100, (need / m.limit) * 100)}%` })),
        el("p", { className: "small", textContent: `${need <= m.limit ? "Fits" : "Does not fit"}: ${file.toFixed(1)} GB file + ${reserve.value} GB conversation = ${need.toFixed(1)} GB of ${m.limit} GB (${m.limitText}).` }),
        el("div", { className: "readout" }, box(`${file.toFixed(1)} GB`, "file size, about"), box(`${read.toFixed(1)} GB`, "read for every token"), box(`${ceiling.toFixed(0)}`, "ceiling, tokens/s"),
          box(`${(ceiling * low).toFixed(0)} to ${(ceiling * high).toFixed(0)}`, `realistic for a ${x.moe ? "mixture of experts" : "dense model"}, tokens/s`), measured ? box(`${measured}`, "measured on this Mac, tokens/s") : ""),
        x.note ? el("p", { className: "small", textContent: x.note }) : "");
    };
    [machine, model, level, reserve].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, "Machine", machine), el("label", {}, "Model", model), el("label", {}, "Quantization", level), el("label", {}, reserveText, reserve)), out);
    draw();
  });
});
