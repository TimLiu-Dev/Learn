// Bits against error: 32 weights before and after rounding.   <section class="sim quant-sim"></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const weights = Array.from({ length: 32 }, (_, i) => Math.sin(i * 1.7) * 0.5 + Math.sin(i * 0.61 + 1) * 0.35 + Math.cos(i * 3.1) * 0.15);
  const roundGroup = (group, bits) => {
    const low = Math.min(...group);
    const scale = (Math.max(...group) - low) / (2 ** bits - 1) || 1;
    return group.map((w) => Math.round((w - low) / scale) * scale + low);
  };
  document.querySelectorAll(".quant-sim").forEach((section) => {
    const bits = el("input", { type: "range", min: 2, max: 8, value: 4 });
    const bitsText = el("span");
    const size = el("select", {}, ...[8, 16, 32].map((n) => el("option", { value: n, textContent: `${n} weights`, selected: n === 32 })));
    const extreme = el("input", { type: "checkbox" });
    const out = el("div", { ariaLive: "polite" });
    const chart = (values, top, label) => {
      const bars = values.map((v, i) => {
        const height = (Math.abs(v) / top) * 48;
        return `<rect x="${i * 10 + 1}" y="${v >= 0 ? 50 - height : 50}" width="8" height="${Math.max(height, 0.6)}" fill="currentColor"/>`;
      }).join("");
      const box = el("div");
      box.innerHTML = `<svg viewBox="0 0 320 100" width="100%" role="img" aria-label="${label}"><line x1="0" x2="320" y1="50" y2="50" stroke="currentColor" stroke-width="0.4"/>${bars}</svg>`;
      return box;
    };
    const draw = () => {
      const [b, n] = [Number(bits.value), Number(size.value)];
      const before = weights.map((w, i) => (extreme.checked && i === 12 ? 6 : w));
      const after = [];
      for (let i = 0; i < before.length; i += n) after.push(...roundGroup(before.slice(i, i + n), b));
      const error = before.reduce((sum, w, i) => sum + Math.abs(w - after[i]), 0) / before.length;
      const typical = weights.reduce((sum, w) => sum + Math.abs(w), 0) / weights.length;
      bitsText.textContent = `Bits: ${b} (${2 ** b} different values for each group)`;
      const readout = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      out.replaceChildren(
        el("p", { className: "small", textContent: "Before" }), chart(before, extreme.checked ? 6 : 1, "Weights before rounding"),
        el("p", { className: "small", textContent: "After" }), chart(after, extreme.checked ? 6 : 1, "Weights after rounding"),
        el("div", { className: "readout" },
          readout(error.toFixed(4), "average error"),
          readout(`${((error / typical) * 100).toFixed(1)}%`, "of a typical weight"),
          readout((b + 32 / n).toFixed(2), "bits per weight, with scale and bias")));
    };
    [bits, size, extreme].forEach((input) => input.addEventListener("input", draw));
    section.append(
      el("div", { className: "fields" }, el("label", {}, bitsText, bits), el("label", {}, "Group size", size), el("label", {}, "One extreme weight ", extreme)), out,
      el("p", { className: "small", textContent: "Real groups often have 64 weights, so the scale and bias cost only 0.5 bits per weight." }));
    draw();
  });
});
