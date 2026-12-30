// Calculator: what must travel between GPUs, and how long does it take?   <section class="sim link-sim"></section>
// Everything here is calculated. Layers, hidden size and KV heads come from the config.json files on Hugging Face (29 December 2026).
// Split across every layer: 2 exchanges per layer (Megatron-LM). With 2 GPUs, each one sends one vector per token and exchange.
// Split by layers: one vector per token at the border, and the new token goes back. Separate machines: the KV cache, once.
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const models = [
    { name: "Qwen3-8B", layers: 36, hidden: 4096, kv: 147456 },
    { name: "Llama 3.3 70B", layers: 80, hidden: 8192, kv: 327680 },
    { name: "Qwen4-35B-A3B", layers: 40, hidden: 2048, kv: 23160, fixed: 64.5e6 },
  ];
  // GB per second in one direction. The delays (ms) are my assumptions, and the reader can change them.
  const links = [
    { name: "NVLink of an H100: 450 GB/s", speed: 450, delay: 1 },
    { name: "PCIe 4 of an L40S: 32 GB/s", speed: 32, delay: 1 },
    { name: "Data centre network, 100 Gbit/s: 12.5 GB/s", speed: 12.5, delay: 2 },
    { name: "Home network, 1 Gbit/s: 0.125 GB/s", speed: 0.125, delay: 4 },
  ];
  const DELAYS = [0.001, 0.01, 0.05, 0.2, 1, 5];
  const time = (s) => (s >= 100 ? `${Math.round(s)} s` : s >= 1 ? `${s.toFixed(1)} s` : s >= 0.1 ? `${Math.round(s * 1000)} ms` : s >= 0.001 ? `${(s * 1000).toFixed(1)} ms` : s >= 0.0001 ? `${(s * 1000).toFixed(2)} ms` : "under 0.1 ms");
  const size = (b) => (b >= 1e9 ? `${(b / 1e9).toFixed(1)} GB` : b >= 1e6 ? `${Math.round(b / 1e6)} MB` : `${Math.round(b / 1e3)} KB`);
  const pick = (list, chosen) => el("select", {}, ...list.map((x, i) => el("option", { value: i, textContent: x.name, selected: i === chosen })));
  document.querySelectorAll(".link-sim").forEach((section) => {
    const model = pick(models, 0), link = pick(links, 0);
    const prompt = el("input", { type: "range", min: 1, max: 64, value: 8 }), promptText = el("span");
    const delay = el("input", { type: "range", min: 0, max: DELAYS.length - 1, value: links[0].delay }), delayText = el("span");
    const speed = el("input", { type: "range", min: 1, max: 40, value: 10 }), speedText = el("span");
    const out = el("div", { ariaLive: "polite" });
    const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
    const draw = () => {
      const m = models[model.value], l = links[link.value], tokens = prompt.value * 1000, wait = DELAYS[delay.value] / 1000;
      promptText.textContent = `Prompt: ${prompt.value},000 tokens`;
      delayText.textContent = `A small message needs ${DELAYS[delay.value]} ms (assumption)`;
      speedText.textContent = `One GPU reads ${speed.value},000 prompt tokens per second (assumption)`;
      const vector = m.hidden * 2, exchanges = 2 * m.layers, seconds = (bytes) => bytes / (l.speed * 1e9);
      const rows = [
        ["Split across every layer", exchanges * vector * tokens, exchanges * (wait + seconds(vector))],
        ["Split by layers", vector * tokens, 2 * wait + seconds(vector)],
        ["Separate reading and writing", m.kv * tokens + (m.fixed ?? 0), 0],
      ];
      const needed = (m.kv * speed.value * 1000) / 1e9;
      const cell = (text, n) => el("td", { textContent: text, className: n ? "n" : "" });
      out.replaceChildren(
        el("div", { className: "table" }, el("table", {},
          el("thead", {}, el("tr", {}, ...["Layout", "Sent for the prompt", "Time for it", "Extra time for each new token"].map((t, i) => el("th", { textContent: t, className: i ? "n" : "" })))),
          el("tbody", {}, ...rows.map(([name, bytes, each]) => el("tr", {}, cell(name), cell(size(bytes), 1), cell(time(seconds(bytes)), 1), cell(each ? time(each) : "none", 1)))))),
        el("div", { className: "readout" },
          box(`${Math.round(1 / rows[0][2]).toLocaleString("en")}`, "tokens/s: the limit from the link alone, split across every layer"),
          box(`${needed.toFixed(1)} GB/s`, "of KV cache from one GPU that only reads"),
          box(needed > l.speed ? "Too slow" : `${Math.max(1, Math.round((needed / l.speed) * 100))}% used`, "this link, for separate machines")));
    };
    link.addEventListener("input", () => { delay.value = links[link.value].delay; });
    [model, link, prompt, delay, speed].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, "Model", model), el("label", {}, "Link between the GPUs, one direction", link), el("label", {}, promptText, prompt), el("label", {}, delayText, delay), el("label", {}, speedText, speed)), out);
    draw();
  });
});
