// Runs the small model of tiny-model.js in the page.   <section class="sim transformer-sim"></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const { letters, heads, tensors, data, test } = window.TINY_MODEL;
  const raw = Int8Array.from(atob(data), (c) => c.charCodeAt(0));
  const w = {};
  let at = 0;
  for (const [name, rows, columns, scale] of tensors) {
    w[name] = Array.from({ length: rows }, (_, r) => Array.from(raw.subarray(at + r * columns, at + (r + 1) * columns), (v) => v * scale));
    at += rows * columns;
  }
  const times = (x, m) => x.map((row) => m[0].map((_, c) => row.reduce((sum, v, i) => sum + v * m[i][c], 0)));
  const add = (a, b) => a.map((row, i) => row.map((v, j) => v + b[i][j]));
  const norm = (x) => x.map((row) => { const size = Math.sqrt(row.reduce((s, v) => s + v * v, 0) / row.length + 1e-5); return row.map((v) => v / size); });
  const softmax = (row) => { const top = Math.max(...row); const e = row.map((v) => Math.exp(v - top)); const sum = e.reduce((a, b) => a + b); return e.map((v) => v / sum); };

  // Returns the shares for the next letter after every position, and the attention shares of the last position.
  const run = (ids, off) => {
    let x = ids.map((id, i) => w.embed[id].map((v, c) => v + (off === "positions" ? 0 : w.pos[i][c])));
    const seen = [];
    for (const layer of [0, 1]) {
      if (off !== "attention") {
        const [q, k, v] = ["Q", "K", "V"].map((part) => times(norm(x), w[`${layer}.${part}`]));
        const size = q[0].length / heads;
        const mixed = x.map(() => []);
        for (let h = 0; h < heads; h++) {
          const part = (row) => row.slice(h * size, (h + 1) * size);
          ids.forEach((_, i) => {
            const share = softmax(k.slice(0, i + 1).map((key) => part(key).reduce((s, value, c) => s + value * q[i][h * size + c], 0) / Math.sqrt(size)));
            for (let c = 0; c < size; c++) mixed[i].push(share.reduce((s, value, j) => s + value * v[j][h * size + c], 0));
            if (i === ids.length - 1) seen.push({ layer, head: h, share });
          });
        }
        x = add(x, times(mixed, w[`${layer}.O`]));
      }
      if (off !== "MLP") x = add(x, times(times(norm(x), w[`${layer}.up`]).map((row) => row.map((v) => Math.max(0, v))), w[`${layer}.down`]));
    }
    const out = norm(x);
    return { next: out.map((row) => softmax(w.embed.map((e) => e.reduce((s, v, c) => s + v * row[c], 0)))), seen };
  };
  const right = (off) => {
    let hits = 0, all = 0;
    for (const word of test) {
      const ids = [0, ...[...word].map((c) => letters.indexOf(c)), 0];
      run(ids.slice(0, -1), off).next.forEach((share, i) => { all++; if (share.indexOf(Math.max(...share)) === ids[i + 1]) hits++; });
    }
    return Math.round((hits / all) * 100);
  };
  const show = (id) => (id === 0 ? "end" : letters[id]);

  document.querySelectorAll(".transformer-sim").forEach((section) => {
    const word = el("input", { value: "q", maxLength: 14, spellcheck: false, autocapitalize: "off", autocomplete: "off" });
    const off = el("select", {}, ...["nothing", "attention", "positions", "MLP"].map((name) => el("option", { value: name, textContent: name })));
    const out = el("div", { ariaLive: "polite" });
    const draw = () => {
      const text = word.value.toLowerCase().replace(/[^a-z]/g, "").slice(0, 14);
      const ids = [0, ...[...text].map((c) => letters.indexOf(c))];
      const { next, seen } = run(ids, off.value);
      const best = next.at(-1).map((share, id) => ({ share, id })).sort((a, b) => b.share - a.share).slice(0, 5);
      const bars = el("div", { className: "bars" }, ...best.flatMap(({ share, id }) => [
        el("p", {}, el("strong", { textContent: show(id) }), el("span", { textContent: `${(share * 100).toFixed(1)}%` })),
        el("div", { style: "height:14px" }, el("i", { style: `width:${share * 100}%` }))]));
      const rows = seen.map(({ layer, head, share }) => el("tr", {}, el("td", { textContent: `Layer ${layer + 1}, head ${head + 1}` }),
        ...share.map((s) => el("td", { className: "n", style: `background:color-mix(in srgb, var(--accent) ${Math.round(s * 60)}%, transparent);padding:4px;min-width:24px`, textContent: Math.round(s * 100) }))));
      out.replaceChildren(
        el("h3", { textContent: text ? `Next letter after “${text}”` : "First letter of a word" }), bars,
        el("h3", { textContent: "What the last letter looks at, in percent" }),
        rows.length ? el("div", { className: "table" }, el("table", {}, el("thead", {}, el("tr", {}, el("th", { textContent: "" }), ...ids.map((id, i) => el("th", { className: "n", style: "padding:4px", textContent: i ? show(id) : "start" })))), el("tbody", {}, ...rows)))
          : el("p", { textContent: "Attention is off. Every letter sees only itself." }),
        el("p", { className: "small", textContent: `Switched off: ${off.value}. On 60 words that were not in the training, the best guess is right for ${right(off.value)}% of the letters. Pure luck would give 4%.` }));
    };
    word.addEventListener("input", draw);
    off.addEventListener("input", draw);
    section.append(el("div", { className: "fields" }, el("label", {}, "Beginning of a word", word), el("label", {}, "Switch off", off)), out);
    draw();
  });
});
