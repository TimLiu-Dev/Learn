// What a repair loop delivers, if its check misses some mistakes.   <section class="sim loop-sim"></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  document.querySelectorAll(".loop-sim").forEach((section) => {
    const slider = (min, max, value) => el("input", { type: "range", min, max, value });
    const [good, found, rounds] = [slider(5, 95, 40), slider(0, 100, 100), slider(1, 12, 5)];
    const [goodText, foundText, roundsText] = [el("span"), el("span"), el("span")];
    const out = el("div", { ariaLive: "polite" });
    const draw = () => {
      const [p, c, n] = [good.value / 100, found.value / 100, Number(rounds.value)];
      const again = (1 - p) * c; // the round was wrong, and the check saw it
      const ended = (1 - again ** n) / (1 - again);
      const parts = [["Right", p * ended, ""], ["Accepted, but wrong", (1 - p) * (1 - c) * ended, "dense"], ["Gave up", again ** n, "dense"]];
      const percent = (x) => `${(x * 100).toFixed(x > 0 && x < 0.1 ? 1 : 0)}%`;
      goodText.textContent = `One round gives right code: ${good.value}%`;
      foundText.textContent = `The check finds a mistake: ${found.value}%`;
      roundsText.textContent = `Rounds at most: ${n}`;
      out.replaceChildren(el("div", { className: "bars" }, ...parts.flatMap(([name, value, kind]) => [
        el("p", {}, el("strong", { textContent: name }), el("span", { textContent: percent(value) })),
        el("div", {}, el("i", { className: kind, style: `width:${value * 100}%` })),
      ])), el("p", { className: "small", textContent: `Average: ${ended.toFixed(1)} rounds. The model assumes that every round is a new, independent try. Real rounds repeat old mistakes, so real loops give up more often.` }));
    };
    [good, found, rounds].forEach((input) => input.addEventListener("input", draw));
    section.append(el("div", { className: "fields" }, el("label", {}, goodText, good), el("label", {}, foundText, found), el("label", {}, roundsText, rounds)), out);
    draw();
  });
});
