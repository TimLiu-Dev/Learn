// Live lab: four agents at the same time, with different beginnings or with the same one.   <section class="prefix-live"><h2/><p/></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  document.querySelectorAll(".prefix-live").forEach((section) => {
    section.classList.add("live");
    const guess = el("input", { type: "text", placeholder: "one short sentence" });
    const live = window.liveModel.panel(section, [el("label", {}, "Your prediction: how much faster is the third case?", guess)]);
    const rows = el("tbody");
    section.append(el("div", { className: "table" }, el("table", {}, el("thead", {}, el("tr", {}, ...["Case", "All answers started after", "Prompt tokens", "From the cache"].map((t) => el("th", { textContent: t })))), rows)));
    const rules = Array.from({ length: 180 }, (_, n) => `Rule ${n + 1}: a report names the service, the time in minutes, the cause and the next step number ${n * 7}.`).join(" ");
    const beginning = () => `Test ${crypto.randomUUID()}. ${rules}`; // new on every run, so that no old cache helps
    const agent = (start, n) => live.ask({ max_tokens: 12, chat_template_kwargs: { enable_thinking: false }, messages: [{ role: "system", content: start }, { role: "user", content: `Agent ${n}: which number does the last rule have? Answer with the number.` }] });
    live.onRun(async () => {
      if (!guess.value.trim()) { live.say("Write your prediction first."); guess.focus(); return; }
      rows.replaceChildren();
      live.say("Loading the model.");
      await live.ask({ max_tokens: 4, messages: [{ role: "user", content: "hi" }] });
      const show = (name, seconds, replies) => {
        const read = replies.reduce((sum, r) => sum + (r.usage?.prompt_tokens ?? 0), 0);
        const cached = replies.every((r) => r.usage?.prompt_tokens_details) ? replies.reduce((sum, r) => sum + (r.usage.prompt_tokens_details.cached_tokens ?? 0), 0) : undefined;
        rows.append(el("tr", {}, el("td", { textContent: name }), el("td", { textContent: `${seconds.toFixed(1)} s` }), el("td", { textContent: read.toLocaleString("en") }), el("td", { textContent: cached === undefined ? "not reported" : cached.toLocaleString("en") })));
      };
      const slowest = (replies) => Math.max(...replies.map((r) => r.wait));
      live.say("Four agents, four different beginnings.");
      let replies = await Promise.all([1, 2, 3, 4].map((n) => agent(beginning(), n)));
      show("Different beginnings, all at once", slowest(replies), replies);
      live.say("Four agents, the same beginning, all at once.");
      let same = beginning();
      replies = await Promise.all([1, 2, 3, 4].map((n) => agent(same, n)));
      show("Same beginning, all at once", slowest(replies), replies);
      live.say("The same beginning, but one agent goes first.");
      same = beginning();
      const first = await agent(same, 1);
      replies = await Promise.all([2, 3, 4].map((n) => agent(same, n)));
      show("Same beginning, one agent goes first", first.seconds + slowest(replies), [first, ...replies]);
      live.say(`Finished. Your prediction was: “${guess.value.trim()}”.`);
    });
  });
});
