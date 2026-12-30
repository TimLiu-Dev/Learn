// An agent with ten steps: which part of each prompt comes from the prefix cache?   <section class="sim prefix-sim"></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const [CLOCK, TOOLS, RULES, THINKING, CALL, RESULT] = [20, 2500, 3500, 500, 60, 1800];
  // The prompt of one step as a list of pieces. Two pieces with the same name have the same tokens.
  const prompt = (step, bad) => {
    const parts = [];
    if (bad.clock) parts.push([`clock ${step}`, CLOCK]);
    parts.push([bad.tools ? `tools, order ${step % 3}` : "tools", TOOLS], ["rules", RULES]);
    for (let i = 1; i < step; i++) {
      if (!bad.thinking || i === step - 1) parts.push([`thinking ${i}`, THINKING]);
      parts.push([`call ${i}`, CALL], [`result ${i}`, RESULT]);
    }
    if (!bad.clock) parts.push([`clock ${step}`, CLOCK]);
    return parts;
  };
  const size = (parts) => parts.reduce((sum, [, n]) => sum + n, 0);
  const common = (a, b) => { let n = 0; for (let i = 0; i < Math.min(a.length, b.length) && a[i][0] === b[i][0]; i++) n += a[i][1]; return n; };

  document.querySelectorAll(".prefix-sim").forEach((section) => {
    const box = (text) => { const input = el("input", { type: "checkbox" }); return [input, el("label", { style: "display:block" }, input, ` ${text}`)]; };
    const [clock, clockLabel] = box("The current time is in the first line");
    const [tools, toolsLabel] = box("The tools come in a new order each time");
    const [thinking, thinkingLabel] = box("Old thinking is removed from the history");
    const block = el("select", {}, ...[[16, "16 tokens"], [256, "256 tokens"], [2048, "2,048 tokens (hybrid models)"]].map(([value, textContent]) => el("option", { value, textContent })));
    const speed = el("select", {}, ...[[3000, "3,000 tokens per second"], [600, "600 tokens per second (large dense model)"]].map(([value, textContent]) => el("option", { value, textContent })));
    const out = el("div", { ariaLive: "polite" });
    const draw = () => {
      const bad = { clock: clock.checked, tools: tools.checked, thinking: thinking.checked };
      const steps = Array.from({ length: 10 }, (_, i) => prompt(i + 1, bad));
      const longest = Math.max(...steps.map(size));
      let read = 0, all = 0;
      const bars = steps.flatMap((parts, i) => {
        const shared = Math.max(0, ...steps.slice(0, i).map((old) => common(old, parts)));
        const cached = Math.floor(shared / block.value) * block.value;
        const total = size(parts);
        read += total - cached; all += total;
        return [el("p", { style: "margin:8px 0 2px" }, el("strong", { textContent: `Step ${i + 1}` }), el("span", { textContent: `${(total - cached).toLocaleString("en-US")} of ${total.toLocaleString("en-US")} tokens read, ${((total - cached) / speed.value).toFixed(1)} s` })),
          el("div", { style: `height:14px;display:flex;width:${(total / longest) * 100}%` }, el("i", { style: `width:${(cached / total) * 100}%;opacity:.35` }), el("i", { className: "dense", style: `width:${((total - cached) / total) * 100}%` }))];
      });
      const number = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      out.replaceChildren(el("div", { className: "readout" }, number(`${Math.round((1 - read / all) * 100)}%`, "of all prompt tokens from the cache"), number(read.toLocaleString("en-US"), "tokens read"), number(`${(read / speed.value).toFixed(0)} s`, "waiting in ten steps")),
        el("div", { className: "bars" }, ...bars), el("p", { className: "small", textContent: "Green: from the cache. Orange: read again or new." }));
    };
    [clock, tools, thinking, block, speed].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { style: "font:.95rem/1.7 var(--sans);margin-bottom:14px" }, clockLabel, toolsLabel, thinkingLabel),
      el("div", { className: "fields" }, el("label", {}, "Block size of the cache", block), el("label", {}, "Reading speed", speed)), out);
    draw();
  });
});
