// Who waits for whom, Python or the GPU?   <section class="sim gpu-queue-sim"></section>
// Python launches 10 kernels, one after the other. A kernel starts when it is launched and the kernel before it has finished.
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const KERNELS = 10;
  const plan = (launch, work, read) => {
    const rows = [];
    let python = 0, gpu = 0;
    for (let i = 0; i < KERNELS; i++) {
      const start = python;
      python += launch;
      const begin = Math.max(python, gpu);
      gpu = begin + work;
      rows.push({ start, launched: python, begin, end: gpu });
      if (read) python = gpu; // reading a number stops Python until the GPU has finished
    }
    return rows;
  };
  document.querySelectorAll(".gpu-queue-sim").forEach((section) => {
    const work = el("input", { type: "range", min: 0.2, max: 4, step: 0.2, value: 0.4 });
    const launch = el("input", { type: "range", min: 0.2, max: 2, step: 0.2, value: 1 });
    const read = el("select", {}, el("option", { value: "", textContent: "only at the end" }), el("option", { value: "1", textContent: "after every kernel" }));
    const [workText, launchText, out] = [el("span"), el("span"), el("div", { ariaLive: "polite" })];
    const draw = () => {
      const [l, w] = [Number(launch.value), Number(work.value)];
      workText.textContent = `The GPU needs ${w.toFixed(1)} ms for one kernel`;
      launchText.textContent = `Python needs ${l.toFixed(1)} ms to launch one`;
      const rows = plan(l, w, Boolean(read.value));
      const [launched, done] = [rows.at(-1).launched, rows.at(-1).end];
      const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      const lane = (name, color, parts) => el("div", { style: "display:flex;align-items:center;gap:8px;margin:6px 0;font:600 .8rem var(--sans)" }, el("span", { style: "width:4em", textContent: name }),
        el("div", { style: "flex:1;height:22px;position:relative;background:var(--soft)" }, ...parts.map(([from, to]) => el("i", { style: `position:absolute;top:0;height:100%;box-sizing:border-box;border-right:1px solid var(--bg);background:${color};left:${(from / done) * 100}%;width:${((to - from) / done) * 100}%` }))));
      out.replaceChildren(
        lane("Python", "var(--accent-2)", rows.map((r) => [r.start, r.launched])),
        lane("GPU", "var(--accent)", rows.map((r) => [r.begin, r.end])),
        el("div", { className: "readout" }, box(`${launched.toFixed(1)} ms`, "stopwatch without waiting"), box(`${done.toFixed(1)} ms`, "real time, with waiting"), box(`${Math.round((1 - (KERNELS * w) / done) * 100)}%`, "of the time the GPU has nothing to do")),
        el("p", { className: "small", textContent: "Time goes from left to right. Filled: works. Empty: waits. Both lines have the same scale." }));
    };
    [work, launch, read].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, workText, work), el("label", {}, launchText, launch), el("label", {}, "Python reads a result", read)), out);
    draw();
  });
});
