// A drawn graph that shows the active node, the state and one sentence for each step.
//   <section class="sim graph-sim"><h2/><p/><script type="application/json">
//   {"height": 300, "nodes": {"check": [180, 90], "write": [180, 200]}, "edges": [["check", "write"], ["write", "check", 60]],
//    "scenarios": [{"label": "...", "steps": [{"on": ["check"], "state": {"round": 0}, "note": "...", "crash": false}]}]}
//   </script></section>
// A scenario can have its own "nodes" and "edges". The drawing is 360 units wide, so the text keeps its size on a phone. The third value of an edge bends it to the side.
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const NS = "http://www.w3.org/2000/svg";
  const svg = (tag, attributes, ...children) => {
    const node = document.createElementNS(NS, tag);
    for (const [key, value] of Object.entries(attributes)) node.setAttribute(key, value);
    node.append(...children);
    return node;
  };
  document.querySelectorAll(".graph-sim").forEach((section, number) => {
    const setup = JSON.parse(section.querySelector("script").textContent);
    let nodes, lines, boxes;
    const half = (name) => [Math.max(30, name.length * 4.6 + 12), 17];
    // The point where the line from `from` to `name` meets the box of `name`.
    const border = (name, from) => {
      const [x, y] = nodes[name], [w, h] = half(name);
      const [dx, dy] = [from[0] - x, from[1] - y];
      const scale = Math.min(w / Math.abs(dx || 1e-9), h / Math.abs(dy || 1e-9));
      return [x + dx * scale, y + dy * scale];
    };
    const marker = (id, color) => svg("marker", { id: `${id}-${number}`, viewBox: "0 0 8 8", refX: 7, refY: 4, markerWidth: 10, markerHeight: 10, markerUnits: "userSpaceOnUse", orient: "auto" }, svg("path", { d: "M0 0L8 4L0 8z", fill: color }));
    const picture = svg("svg", { viewBox: `0 0 360 ${setup.height}`, role: "img", style: "display:block;width:100%;max-width:440px;margin:0 auto;font:14px var(--sans)" },
      svg("defs", {}, marker("arrow", "var(--muted)"), marker("arrow-on", "var(--accent)")));
    const build = () => {
      const scenario = { ...setup, ...setup.scenarios[choice.value] };
      nodes = scenario.nodes;
      picture.setAttribute("aria-label", `Graph with the nodes ${Object.keys(nodes).join(", ")}`);
      picture.replaceChildren(picture.querySelector("defs"));
      lines = scenario.edges.map(([from, to, bend = 0]) => {
        const [a, b] = [nodes[from], nodes[to]];
        const length = Math.hypot(b[0] - a[0], b[1] - a[1]);
        const middle = [(a[0] + b[0]) / 2 + ((b[1] - a[1]) / length) * bend, (a[1] + b[1]) / 2 - ((b[0] - a[0]) / length) * bend];
        const [start, end] = [border(from, middle), border(to, middle)];
        const line = svg("path", { d: `M${start} Q${middle} ${end}`, fill: "none" });
        picture.append(line);
        return { from, to, line };
      });
      boxes = Object.entries(nodes).map(([name, [x, y]]) => {
        const [w, h] = half(name);
        const box = svg("rect", { x: x - w, y: y - h, width: 2 * w, height: 2 * h, rx: /^(START|END)$/.test(name) ? 17 : 6 });
        const text = svg("text", { x, y: y + 5, "text-anchor": "middle" }, name);
        picture.append(box, text);
        return { name, box, text };
      });
    };
    const choice = el("select", {}, ...setup.scenarios.map((s, i) => el("option", { value: i, textContent: s.label })));
    const step = el("button", { type: "button", className: "main", textContent: "Next step" });
    const play = el("button", { type: "button", textContent: "Play" });
    const again = el("button", { type: "button", textContent: "Start again" });
    const note = el("p", { ariaLive: "polite" });
    const state = el("tbody");
    let at = 0, timer;

    const draw = () => {
      const steps = setup.scenarios[choice.value].steps;
      const now = steps[at], before = steps[at - 1];
      for (const { name, box, text } of boxes) {
        const on = now.on.includes(name);
        const color = now.crash ? "var(--bad)" : "var(--accent)";
        box.setAttribute("style", `fill:${on ? color : "var(--panel)"};stroke:${on ? color : "var(--muted)"}`);
        text.setAttribute("style", `fill:${on ? "var(--bg)" : "var(--text)"};font-weight:${on ? 600 : 400}`);
      }
      for (const { from, to, line } of lines) {
        const used = before && !now.jump && before.on.includes(from) && now.on.includes(to);
        line.setAttribute("style", `stroke:var(${used ? "--accent" : "--muted"});stroke-width:${used ? 2.5 : 1.3}`);
        line.setAttribute("marker-end", `url(#arrow${used ? "-on" : ""}-${number})`);
      }
      note.textContent = `Step ${at + 1} of ${steps.length}. ${now.note}`;
      state.replaceChildren(...Object.entries(now.state).map(([key, value]) => {
        const text = typeof value === "string" ? value : JSON.stringify(value);
        const changed = before && JSON.stringify(before.state[key]) !== JSON.stringify(value);
        return el("tr", {}, el("td", {}, el("code", { textContent: key })), el("td", {}, changed ? el("strong", { textContent: text }) : text));
      }));
      step.disabled = play.disabled = at === steps.length - 1;
      if (step.disabled) stop();
    };
    const stop = () => { clearInterval(timer); timer = undefined; play.textContent = "Play"; };
    const next = () => { if (at < setup.scenarios[choice.value].steps.length - 1) { at++; draw(); } };
    step.addEventListener("click", () => { stop(); next(); });
    play.addEventListener("click", () => { if (timer) { stop(); return; } play.textContent = "Pause"; timer = setInterval(next, 1600); next(); });
    again.addEventListener("click", () => { stop(); at = 0; draw(); });
    choice.addEventListener("change", () => { stop(); at = 0; build(); draw(); });
    section.append(el("div", { className: "fields" }, el("label", {}, "What happens", choice)), picture, el("div", { className: "buttons" }, step, play, again), note,
      el("div", { className: "table" }, el("table", {}, el("thead", {}, el("tr", {}, el("th", { textContent: "State" }), el("th", { textContent: "Value (bold: changed in this step)" }))), state)));
    build();
    draw();
  });
});
