// Lesson 9: temperature and filters on real chances of Qwen4-35B-A3B oQ8e (oMLX 0.8.7, 2026-12-28, thinking off).
// Mount: <section class="sim sampling-sim">. The numbers are the 20 best first tokens with their log-probabilities.
document.addEventListener("DOMContentLoaded", () => {
  const mount = document.querySelector(".sampling-sim");
  if (!mount) return;
  const { el } = window.courseTools;
  const PROMPTS = {
    "Invent a name for a coffee shop on the moon.": [["Tr", -0.501], ["Reg", -1.126], ["L", -4.001], ["Sel", -4.876], ["The", -5.001], ["Re", -5.001], ["**", -5.751], ["Cr", -5.751], ["Dark", -6.126], ["D", -6.126], ["Full", -6.376], ["Sea", -6.376], ["St", -6.564], ["M", -6.564], ["Low", -6.689], ["Se", -6.751], ["Trans", -6.751], ["S", -7.314], ["Moon", -7.439], ["REG", -7.939]],
    "Write one word that rhymes with light.": [["Night", -0.82], ["Bright", -1.32], ["bright", -1.445], ["night", -3.07], ["Fight", -6.32], ["Knight", -6.82], ["White", -6.945], ["Tonight", -6.945], ["·bright", -7.195], ["Right", -7.445], ["white", -7.445], ["Height", -7.57], ["Flight", -7.57], ["kite", -7.695], ["right", -8.195], ["flight", -8.445], ["·night", -8.57], ["fight", -8.57], ["height", -8.82], ["Write", -9.32]],
    "Complete the sentence: The sky is": [["blue", -0.135], ["The", -2.26], ["**", -4.26], ["clear", -6.01], ["Blue", -6.385], ["over", -7.385], ["beautiful", -7.385], ["*", -7.51], ["Clear", -8.635], ["bright", -9.322], ["-blue", -9.447], ["·blue", -9.572], ["dark", -10.01], ["above", -10.197], ["\"", -10.197], ["Azure", -10.322], ["deep", -10.385], ["bl", -10.447], ["-", -10.697], ["purple", -10.697]],
  };
  const select = (label, options) => {
    const node = el("select", {}, ...options.map((text) => el("option", { textContent: text })));
    fields.append(el("label", {}, label, node));
    node.addEventListener("change", draw);
    return node;
  };
  const slider = (label, props) => {
    const value = el("strong");
    const node = el("input", { type: "range", ...props });
    fields.append(el("label", {}, el("span", {}, `${label}: `, value), node));
    node.addEventListener("input", draw);
    return { get value() { return Number(node.value); }, show: (text) => { value.textContent = text; } };
  };
  const fields = el("div", { className: "fields" });
  mount.append(fields);
  const prompt = select("Prompt", Object.keys(PROMPTS));
  const order = select("The filters look at", ["the original chances (oMLX, llama.cpp)", "the chances after temperature (vLLM)"]);
  const temperature = slider("Temperature", { min: 0, max: 2.5, step: 0.1, value: 1 });
  const topK = slider("top_k", { min: 0, max: 20, step: 1, value: 0 });
  const topP = slider("top_p", { min: 0.05, max: 1, step: 0.05, value: 1 });
  const minP = slider("min_p", { min: 0, max: 0.5, step: 0.01, value: 0 });
  const bars = el("div", { className: "bars" });
  const note = el("p", { className: "small", ariaLive: "polite" });
  const dice = el("button", { type: "button", textContent: "Draw 30 tokens" });
  const drawn = el("p", { className: "small", ariaLive: "polite" });
  mount.append(note, bars, el("div", { className: "buttons" }, dice), drawn);

  const softmax = (logs, t) => {
    const scores = logs.map((l) => Math.exp((l - logs[0]) / t));
    const sum = scores.reduce((a, b) => a + b);
    return scores.map((s) => s / sum);
  };
  // The list is sorted, so every filter keeps the first n tokens.
  const kept = (chances) => {
    let n = topK.value || chances.length;
    let sum = 0;
    const nucleus = chances.findIndex((p) => (sum += p) >= topP.value - 1e-9) + 1;
    if (nucleus > 0) n = Math.min(n, nucleus);
    const limit = chances.findIndex((p) => p < minP.value * chances[0]);
    return limit > 0 ? Math.min(n, limit) : n;
  };
  let now = [];
  function draw() {
    const table = PROMPTS[prompt.value], logs = table.map(([, l]) => l), t = temperature.value;
    temperature.show(t.toFixed(1)); topK.show(topK.value || "off"); topP.show(topP.value === 1 ? "off" : topP.value.toFixed(2)); minP.show(minP.value ? minP.value.toFixed(2) : "off");
    const n = t === 0 ? 1 : kept(softmax(logs, order.selectedIndex ? t : 1));
    const chances = t === 0 ? [1] : softmax(logs.slice(0, n), t);
    now = table.slice(0, n).map(([token], i) => [token, chances[i]]);
    bars.replaceChildren(...now.slice(0, 10).flatMap(([token, p]) => [
      el("p", {}, el("strong", { textContent: token }), el("span", { textContent: `${(p * 100).toFixed(1)}%` })),
      Object.assign(el("div", {}, Object.assign(el("i"), { style: `width:${p * 100}%` })), { style: "height:12px" }),
    ]));
    note.textContent = t === 0 ? "Temperature 0: always the most likely token. No chance is involved." : `${n} of these 20 tokens can still be chosen.${n > 10 ? " The first 10 are shown." : ""}`;
    drawn.textContent = "";
  }
  dice.addEventListener("click", () => {
    const counts = new Map();
    for (let i = 0; i < 30; i++) {
      let r = Math.random();
      const [token] = now.find(([, p]) => (r -= p) < 0) ?? now[now.length - 1];
      counts.set(token, (counts.get(token) ?? 0) + 1);
    }
    drawn.textContent = [...counts].sort((a, b) => b[1] - a[1]).map(([token, count]) => `${token} × ${count}`).join(", ");
  });
  draw();
});
