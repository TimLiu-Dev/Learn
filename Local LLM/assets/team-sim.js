// Tokens that one agent and a team read for the same files.   <section class="sim team-sim"></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const START = 400; // instructions and tools, read again in every call
  const REPORT = 40; // what a worker reports about one file
  document.querySelectorAll(".team-sim").forEach((section) => {
    const slider = (min, max, step, value) => el("input", { type: "range", min, max, step, value });
    const [files, size, workers] = [slider(4, 40, 1, 16), slider(200, 8000, 200, 400), slider(2, 8, 1, 4)];
    const [filesText, sizeText, workersText] = [el("span"), el("span"), el("span")];
    const out = el("figure", { ariaLive: "polite" });
    const draw = () => {
      const [n, d, w] = [files, size, workers].map((input) => Number(input.value));
      const share = Math.ceil(n / w);
      const join = START + n * REPORT;
      const systems = [
        ["One agent, one file in each turn", (n + 1) * START + (d * n * (n + 1)) / 2, START + n * d, "dense"],
        ["One agent, all files in one turn", 2 * START + n * d, START + n * d, "dense"],
        [`Lead and ${w} workers`, START + w * 2 * START + n * d + join, Math.max(START + share * d, join), ""],
      ];
      const count = (x) => (x >= 1000 ? `${(x / 1000).toFixed(x < 10000 ? 1 : 0)}k` : `${x}`);
      const bars = (title, column) => {
        const most = Math.max(...systems.map((s) => s[column]));
        return [el("h3", { textContent: title }), el("div", { className: "bars" }, ...systems.flatMap((s) => [
          el("p", {}, el("strong", { textContent: s[0] }), el("span", { textContent: `${count(s[column])} tokens` })),
          el("div", {}, el("i", { className: s[3], style: `width:${(s[column] / most) * 100}%` }))]))];
      };
      filesText.textContent = `Files: ${n}`;
      sizeText.textContent = `Tokens in each file: ${d.toLocaleString("en")}`;
      workersText.textContent = `Workers: ${w}`;
      out.replaceChildren(...bars("Read in all calls together", 1), ...bars("Largest single prompt", 2),
        el("figcaption", { textContent: "A simple calculation without thinking and without cache. A prompt cache makes the repeated part fast to read, but it stays in the context window." }));
    };
    [files, size, workers].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, filesText, files), el("label", {}, sizeText, size), el("label", {}, workersText, workers)), out);
    draw();
  });
});
