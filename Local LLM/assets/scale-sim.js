// Simulator: autoscaling of model servers during a peak.   <section class="sim scale-sim"></section>
// One pod runs 32 requests at once and needs 7.5 s for each (the fake GPU of Lesson 47), so it finishes about 4.3 per second.
// Every 15 s the autoscaler calculates: pods = round up (total ÷ target per pod). It removes pods only after 5 quiet minutes.
function simulateScaling({ peak, start, metric, least }) {
  const SLOTS = 32, ANSWER = 7.5, MOST = 6, STEP = 1, END = 40 * 60;
  const target = { cpu: 0.7, waiting: 5, all: 24 }[metric];
  let inside = 0, ready = least, coming = [], arrived = 0, late = 0, podSeconds = 0, worst = 0, most = least;
  const wishes = [], minutes = [];
  for (let t = 0; t < END; t += STEP) {
    const rate = t >= 300 && t < 1500 ? peak : 1;
    coming = coming.filter((at) => at > t || (ready++, false));
    inside += rate * STEP;
    arrived += rate * STEP;
    inside -= Math.min(inside, SLOTS * ready) * Math.min(1, STEP / ANSWER);
    const waiting = Math.max(0, inside - SLOTS * ready), wait = waiting / ((SLOTS * ready) / ANSWER);
    if (wait > 5) late += rate * STEP;
    worst = Math.max(worst, wait);
    const pods = ready + coming.length;
    if (t % 15 === 0) {
      const total = { cpu: 0.3 * pods, waiting, all: inside }[metric];
      const near = Math.abs(total / pods / target - 1) <= 0.1; // the tolerance of Kubernetes
      wishes.push([t, near ? pods : Math.min(MOST, Math.max(least, Math.ceil(total / target)))]);
      while (wishes[0][0] < t - 300) wishes.shift();
      const wish = Math.max(...wishes.map((w) => w[1]));
      if (wishes[wishes.length - 1][1] > pods) for (let i = pods; i < wishes[wishes.length - 1][1]; i++) coming.push(t + start);
      else if (wish < pods) { const gone = Math.min(pods - wish, coming.length); coming.splice(coming.length - gone, gone); ready -= pods - wish - gone; }
    }
    podSeconds += (ready + coming.length) * STEP;
    most = Math.max(most, ready + coming.length);
    if (t % 60 === 0) minutes.push({ wait, ready });
  }
  return { minutes, worst, late: late / arrived, hours: podSeconds / 3600, most };
}

if (typeof document !== "undefined") document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  document.querySelectorAll(".scale-sim").forEach((section) => {
    const slider = (min, max, step, value) => [el("input", { type: "range", min, max, step, value }), el("span")];
    const [peak, peakText] = slider(2, 20, 1, 12), [start, startText] = slider(15, 600, 15, 240), [least, leastText] = slider(1, 6, 1, 1);
    const metric = el("select", {}, ...[["cpu", "CPU use (target 70%)"], ["waiting", "Waiting requests (target 5 per pod)"], ["all", "Running + waiting (target 24 per pod)"]]
      .map(([value, textContent]) => el("option", { value, textContent })));
    const out = el("div", { ariaLive: "polite" });
    const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
    const row = (values, high, color) => el("div", { style: "display:flex;align-items:flex-end;gap:1px;height:80px;border-bottom:1px solid var(--muted)" },
      ...values.map((v) => el("i", { style: `flex:1;height:${Math.min(100, (v / high) * 100)}%;background:var(${color})` })));
    const draw = () => {
      peakText.textContent = `Peak from minute 5 to 25: ${peak.value} requests per second`;
      startText.textContent = `A new pod is ready after ${start.value} seconds`;
      leastText.textContent = `At least ${least.value} ${least.value === "1" ? "pod" : "pods"}`;
      const r = simulateScaling({ peak: +peak.value, start: +start.value, least: +least.value, metric: metric.value });
      const top = Math.max(60, ...r.minutes.map((m) => m.wait));
      out.replaceChildren(
        el("p", { className: "small", textContent: `Waiting time in the queue, minute 0 to 40 (full height: ${Math.round(top)} s)` }), row(r.minutes.map((m) => m.wait), top, "--accent-2"),
        el("p", { className: "small", textContent: "Pods that are ready (full height: 6)" }), row(r.minutes.map((m) => m.ready), 6, "--accent"),
        el("div", { className: "readout" },
          box(`${Math.round(r.late * 100)}%`, "of the requests waited more than 5 s"),
          box(r.worst < 1 ? "none" : `${Math.round(r.worst).toLocaleString("en")} s`, "longest wait"),
          box(r.hours.toFixed(1), "GPU hours paid in 40 minutes")));
    };
    [peak, start, least, metric].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, "Scale by", metric), el("label", {}, peakText, peak), el("label", {}, startText, start), el("label", {}, leastText, least)), out);
    draw();
  });
});
