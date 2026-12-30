// Simulator: a model server in a peak, with waiting line, impatient users and retries.   <section class="sim overload-sim"></section>
// The server starts 4 requests per second. Users leave after 10 seconds without a first token. Normal load: 3 per second.
function simulateOverload({ peak, limit, retries, budget, cancel }) {
  const SPEED = 4, PATIENCE = 10, FROM = 60, TO = 180, END = 600;
  const queue = [], again = new Map(), seconds = [];
  let carry = 0, power = 0, tokens = 5, useful = 0, wasted = 0, wanted = 0, happy = 0, recovered = null;
  const retry = (t, user) => { // a failed user tries again one second later
    if (user.tries >= retries || (budget && tokens < 1)) return;
    if (budget) tokens--;
    again.set(t + 1, [...(again.get(t + 1) || []), { ...user, tries: user.tries + 1 }]);
  };
  for (let t = 0; t < END; t++) {
    const busy = t >= FROM && t < TO;
    carry += busy ? peak : 3;
    const users = Array.from({ length: Math.floor(carry) }, () => ({ tries: 0, peak: busy }));
    carry -= users.length;
    tokens = Math.min(20, tokens + users.length * 0.1);
    wanted += users.length;
    for (const user of [...users, ...(again.get(t) || [])]) {
      if (queue.length >= limit) retry(t, user);
      else queue.push({ user, since: t, gone: false });
    }
    again.delete(t);
    for (const place of queue) if (!place.gone && t - place.since >= PATIENCE) { place.gone = true; retry(t, place.user); }
    if (cancel) for (let i = queue.length - 1; i >= 0; i--) if (queue[i].gone) queue.splice(i, 1);
    let good = 0;
    for (power = Math.min(power + SPEED, SPEED); power >= 1 && queue.length; power--) {
      if (queue.shift().gone) wasted++; else { good++; useful++; happy++; }
    }
    seconds.push(good);
    if (t >= TO && recovered === null && queue.length < SPEED) recovered = t - TO;
  }
  return { seconds, happy: happy / wanted, wasted: wasted / Math.max(1, wasted + useful), recovered };
}

if (typeof document !== "undefined") document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  document.querySelectorAll(".overload-sim").forEach((section) => {
    const peak = el("input", { type: "range", min: 3, max: 16, value: 8 }), peakText = el("span");
    const pick = (...options) => el("select", {}, ...options.map(([value, textContent]) => el("option", { value, textContent })));
    const limit = pick(["100000", "no limit"], ["80", "80 places (20 s)"], ["24", "24 places (6 s)"], ["8", "8 places (2 s)"]);
    const retries = pick(["3", "up to 3 times"], ["budget", "up to 3 times, with a budget of 10%"], ["0", "never"]);
    const cancel = pick(["", "stays in the queue"], ["1", "leaves the queue"]);
    const out = el("div", { ariaLive: "polite" });
    const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
    const draw = () => {
      peakText.textContent = `Peak in minute 2 and 3: ${peak.value} requests per second (the server can do 4)`;
      const r = simulateOverload({ peak: +peak.value, limit: +limit.value, retries: retries.value === "0" ? 0 : 3, budget: retries.value === "budget", cancel: !!cancel.value });
      const bars = Array.from({ length: 60 }, (_, i) => r.seconds.slice(i * 10, i * 10 + 10).reduce((a, b) => a + b, 0) / 40);
      out.replaceChildren(
        el("p", { className: "small", textContent: "Useful answers in 10 minutes (full height: 4 per second)" }),
        el("div", { style: "display:flex;align-items:flex-end;gap:1px;height:90px;border-bottom:1px solid var(--muted)" },
          ...bars.map((b, i) => el("i", { style: `flex:1;height:${b * 100}%;background:var(${i >= 6 && i < 18 ? "--accent-2" : "--accent"})` }))),
        el("div", { className: "readout" },
          box(`${Math.round(r.happy * 100)}%`, "of the users got an answer in time"),
          box(`${Math.round(r.wasted * 100)}%`, "of the GPU work was for users who had left"),
          box(r.recovered === null ? "not in 7 min" : `${r.recovered} s`, "after the peak until the queue is empty")));
    };
    [peak, limit, retries, cancel].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, peakText, peak), el("label", {}, "Places in the queue", limit), el("label", {}, "Users try again", retries), el("label", {}, "A request whose user has left", cancel)), out);
    draw();
  });
});
