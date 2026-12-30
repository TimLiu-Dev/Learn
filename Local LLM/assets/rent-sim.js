// Calculator: which rented GPU for which model, and what a session costs.   <section class="sim rent-sim"></section>
// Prices: current/facts.js. Memory and bandwidth: NVIDIA product pages.
// Models: file sizes and configs from Hugging Face. kv = bytes per token at 16 bits, only the layers with full attention.
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const { gpus } = window.FACTS.prices;
  const models = [
    { name: "Qwen3-8B-FP8 (dense)", weights: 9.4, read: 9.4, kv: 147456 },
    { name: "Qwen3.8-27B-FP8 (dense)", weights: 30.9, read: 30.9, kv: 65536 },
    { name: "Qwen4-35B-A3B-FP8 (mixture of experts)", weights: 39.7, read: 3.2, kv: 23200, note: "The KV cache is measured (Lesson 13). This model also keeps a table of about 20.5 GB in the normal memory of the machine, not on the GPU." },
  ];
  const WORK = 2; // GB for the program itself. An assumption: vLLM prints the real number at the start.
  const pick = (list, chosen) => el("select", {}, ...list.map((x, i) => el("option", { value: i, textContent: x.name, selected: i === chosen })));
  document.querySelectorAll(".rent-sim").forEach((section) => {
    const gpu = pick(gpus, 1), model = pick(models, 0);
    const length = el("input", { type: "range", min: 1, max: 32, value: 4 }), lengthText = el("span");
    const hours = el("input", { type: "range", min: 1, max: 24, value: 2 }), hoursText = el("span");
    const out = el("div", { ariaLive: "polite" });
    const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
    const draw = () => {
      const g = gpus[gpu.value], m = models[model.value];
      lengthText.textContent = `Tokens in one conversation: ${length.value},000`;
      hoursText.textContent = `Rented for ${hours.value} ${hours.value === "1" ? "hour" : "hours"}`;
      const free = g.memory - m.weights - WORK;
      const users = Math.max(0, Math.floor((free * 1e9) / (m.kv * length.value * 1000)));
      out.replaceChildren(
        el("div", { className: "bar" }, el("i", { className: free < 0 ? "over" : "", style: `width:${Math.min(100, ((m.weights + WORK) / g.memory) * 100)}%` })),
        el("p", { className: "small", textContent: free < 0
          ? `Does not fit: ${m.weights} GB of weights and about ${WORK} GB for the program, on ${g.memory} GB.`
          : `${m.weights} GB of weights and about ${WORK} GB for the program. ${free.toFixed(1)} GB are left for conversations.` }),
        el("div", { className: "readout" },
          box(free < 0 ? "none" : users.toLocaleString("en"), "conversations in memory at once, at most"),
          box((g.bandwidth / m.read).toFixed(0), "ceiling for one user, tokens/s"),
          box(`$${(g.price * hours.value).toFixed(2)}`, `for the GPU, at $${g.price.toFixed(2)} per hour`)),
        m.note ? el("p", { className: "small", textContent: m.note }) : "");
    };
    [gpu, model, length, hours].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, "GPU", gpu), el("label", {}, "Model", model), el("label", {}, lengthText, length), el("label", {}, hoursText, hours)), out);
    draw();
  });
});
