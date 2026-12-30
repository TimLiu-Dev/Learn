// Lesson 26.  1. <section class="sim scan-sim">: resolution of a scan, tokens and height of the letters.
//             2. <section class="live-picture">: draws random amounts, sends the picture to the local model, counts the errors.
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
  const n = (x) => Math.round(x).toLocaleString("en-US");

  document.querySelectorAll(".scan-sim").forEach((section) => {
    const dpi = el("input", { type: "range", min: 40, max: 300, step: 5, value: 100 });
    const point = el("select", {}, ...[6, 8, 10, 12].map((p) => el("option", { value: p, textContent: `${p} pt`, selected: p === 8 })));
    const pages = el("input", { type: "number", min: 1, max: 500, value: 1 });
    const label = el("span"), out = el("div", { ariaLive: "polite" });
    const draw = () => {
      const [w, h] = [8.27 * dpi.value, 11.69 * dpi.value]; // A4 in inches
      const tokens = Math.round(w / 32) * Math.round(h / 32);
      const letter = (point.value / 72) * dpi.value * 0.7; // a capital letter is about 70% of the font size
      label.textContent = `Resolution of the scan: ${dpi.value} dots per inch`;
      out.replaceChildren(el("div", { className: "readout" },
        box(`${n(w)} × ${n(h)}`, "pixels for one A4 page"), box(n(tokens), "tokens for one page"), box(n(tokens * Math.max(1, pages.value)), "tokens for all pages"),
        box(letter.toFixed(0), "pixels: height of a capital letter")),
      el("p", { className: "small", textContent: letter < 7 ? "Fewer than 7 pixels for a letter: 6 and 8 look almost the same. Expect wrong digits." : letter < 12 ? "Readable for a person. Check every number that matters." : "Enough pixels for the letters. More dots cost tokens and bring little." }));
    };
    [dpi, point, pages].forEach((x) => x.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, label, dpi), el("label", {}, "Size of the smallest text", point), el("label", {}, "Number of pages", pages)), out);
    draw();
  });

  document.querySelectorAll(".live-picture").forEach((section) => {
    const size = el("input", { type: "range", min: 7, max: 30, value: 12 });
    const label = el("span");
    const canvas = el("canvas", { width: 512, height: 256 });
    canvas.style.cssText = "width:100%;max-width:512px;display:block;border:1px solid var(--line);margin-bottom:14px";
    let amounts = [];
    const draw = () => {
      label.textContent = `Height of the text: ${size.value} pixels`;
      const pen = canvas.getContext("2d");
      pen.fillStyle = "#fff"; pen.fillRect(0, 0, 512, 256);
      pen.fillStyle = "#555"; pen.font = `${size.value}px Helvetica, Arial, sans-serif`;
      amounts = Array.from({ length: 6 }, () => (100 + Math.random() * 9899).toFixed(2));
      amounts.forEach((text, i) => pen.fillText(text, 30 + (i % 2) * 230, 50 + Math.floor(i / 2) * 75));
      const pixels = pen.getImageData(0, 0, 512, 256);
      for (let i = 0; i < pixels.data.length; i += 4) { const grey = pixels.data[i] - Math.random() * 90; pixels.data[i] = pixels.data[i + 1] = pixels.data[i + 2] = grey; }
      pen.putImageData(pixels, 0, 0);
    };
    size.addEventListener("input", draw);
    const again = el("button", { type: "button", textContent: "New numbers" });
    again.addEventListener("click", draw);
    section.append(canvas, el("div", { className: "buttons" }, again));
    const live = window.liveModel.panel(section, [el("label", {}, label, size)]);
    const answer = el("div", { className: "answer", hidden: true }), readout = el("div", { className: "readout" });
    section.append(answer, readout);
    draw();
    live.onRun(async () => {
      const printed = [...amounts];
      answer.hidden = false; answer.textContent = ""; readout.replaceChildren();
      live.say("The model reads the picture. The first request also loads the model.");
      const r = await live.ask({ temperature: 0, max_tokens: 1500, chat_template_kwargs: { enable_thinking: false }, messages: [{ role: "user", content: [
        { type: "image_url", image_url: { url: canvas.toDataURL("image/png") } },
        { type: "text", text: "Copy the six numbers in this picture, one per line, from left to right and from top to bottom. Write only the numbers." }] }] },
      (text, thinking) => { if (!thinking) answer.append(text); });
      const read = r.text.match(/\d+[.,]\d+/g) ?? [];
      const right = printed.filter((x, i) => read[i]?.replace(",", ".") === x).length;
      readout.replaceChildren(box(`${right} of 6`, "numbers right"), box(printed.filter((x, i) => read[i]?.replace(",", ".") !== x).join("  ") || "none", "printed, but read wrong"), box(r.usage?.prompt_tokens ?? "?", "tokens read, with the picture"));
      live.say("Finished. The page knows the right numbers because it drew them. With a real scan, nobody tells you.");
    });
  });
});
