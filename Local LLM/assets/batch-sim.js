// Static or continuous batching: who waits for whom?   <section class="sim batch-sim"></section>
// One step = one pass of the model. Every running request writes one token in each step.
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const WORK = [["A", 0, 4], ["B", 0, 20], ["C", 0, 6], ["D", 0, 5], ["E", 2, 8], ["F", 3, 3], ["G", 5, 12], ["H", 6, 4]].map(([name, arrives, tokens]) => ({ name, arrives, tokens }));
  const plan = (slots, continuous) => {
    const jobs = WORK.map((w) => ({ ...w, left: w.tokens, cells: [] }));
    for (let t = 0; jobs.some((j) => j.left > 0 || j.running); t++) {
      const running = jobs.filter((j) => j.running);
      if (continuous || running.length === 0) jobs.filter((j) => !j.running && j.left > 0 && j.arrives <= t).slice(0, slots - running.length).forEach((j) => { j.running = true; });
      jobs.forEach((j) => {
        j.cells.push(j.running ? (j.left > 0 ? "write" : "idle") : j.left > 0 && j.arrives <= t ? "wait" : "");
        if (j.running && j.left > 0 && --j.left === 0) j.end = t + 1;
        if (continuous && j.left === 0) j.running = false;
      });
      // Static: the group leaves only when its longest request is complete.
      if (!continuous && jobs.filter((j) => j.running).every((j) => j.left === 0)) jobs.forEach((j) => { j.running = false; });
    }
    return jobs;
  };
  document.querySelectorAll(".batch-sim").forEach((section) => {
    const kind = el("select", {}, el("option", { value: "", textContent: "Static: the group ends together" }), el("option", { value: "1", textContent: "Continuous: a free place is used at once" }));
    const slots = el("select", {}, ...[1, 2, 4, 8].map((n) => el("option", { value: n, textContent: n, selected: n === 4 })));
    const out = el("div", { ariaLive: "polite" });
    const color = { write: "var(--accent)", wait: "var(--line)", idle: "transparent", "": "transparent" };
    const draw = () => {
      const jobs = plan(Number(slots.value), Boolean(kind.value));
      const steps = Math.max(...jobs.map((j) => j.end));
      const first = jobs.map((j) => j.cells.indexOf("write") + 1 - j.arrives);
      const used = jobs.reduce((sum, j) => sum + j.tokens, 0) / (steps * slots.value);
      const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      out.replaceChildren(
        el("div", { className: "readout" }, box(steps, "steps for all requests"), box(`${Math.round(used * 100)}%`, "of the places did work"), box((first.reduce((a, b) => a + b, 0) / first.length).toFixed(1), "steps to the first token, average")),
        ...jobs.map((j) => el("div", { style: "display:flex;align-items:center;gap:8px;margin:4px 0;font:600 .8rem var(--sans)" }, el("span", { style: "width:1.2em", textContent: j.name }),
          el("div", { style: `flex:1;display:grid;grid-template-columns:repeat(${steps},1fr);gap:1px` }, ...Array.from({ length: steps }, (_, t) => el("i", { style: `height:14px;background:${color[j.cells[t] || ""]};${j.cells[t] === "idle" ? "border:1px dashed var(--muted);box-sizing:border-box" : ""}` })))),
        ),
        el("p", { className: "small", textContent: "Filled: writes a token. Grey: waits. Dashed: complete, but the place is still blocked." }));
    };
    [kind, slots].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, "Method", kind), el("label", {}, "Places in the batch", slots)), out);
    draw();
  });
});
