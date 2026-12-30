// Simulator: how much of the window do tool descriptions use?   <section class="sim tool-cost-sim"></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  document.querySelectorAll(".tool-cost-sim").forEach((section) => {
    const slider = (min, max, step, value) => el("input", { type: "range", min, max, step, value });
    const servers = slider(0, 10, 1, 3), tools = slider(1, 40, 1, 20), size = slider(50, 800, 10, 300), speed = slider(300, 6000, 100, 2000);
    const windowSize = el("select", {}, ...[16, 32, 64, 128, 256].map((n) => el("option", { value: n * 1024, textContent: `${n}k tokens`, selected: n === 32 })));
    const names = [servers, tools, size, speed].map(() => el("span"));
    const out = el("div", { ariaLive: "polite" });
    const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
    const draw = () => {
      const count = servers.value * tools.value;
      const cost = count * size.value;
      const share = (cost / windowSize.value) * 100;
      [`Servers: ${servers.value}`, `Tools in each server: ${tools.value}`, `Tokens for one tool: ${size.value}`, `Your Mac reads ${speed.value} tokens per second`].forEach((text, i) => { names[i].textContent = text; });
      out.replaceChildren(
        el("div", { className: "bar" }, el("i", { className: share > 100 ? "over" : "", style: `width:${Math.min(100, share)}%` })),
        el("div", { className: "readout" }, box(`${count}`, "tools to choose from"), box(cost.toLocaleString("en"), "tokens before your first word"),
          box(`${share.toFixed(0)}%`, share > 100 ? "of the window: it does not fit" : "of the window"), box(`${(cost / speed.value).toFixed(1)} s`, "more waiting, without a cache")));
    };
    [servers, tools, size, speed, windowSize].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, ...[servers, tools, size, speed].map((input, i) => el("label", {}, names[i], input)), el("label", {}, "Window", windowSize)), out);
    draw();
  });
});
