// Shows current/facts.js on the pages. An unknown name is an error, so tools/check-in-browser.mjs finds it.
// <span data-now="fast.name">     one value: a role (main, free, fast) and a field of its model, or a path such as prices.hosted.read
// <span data-checked="models">    the day of the last check, with a warning when it is old
// <div data-facts="models">       a complete table
(() => {
  const facts = window.FACTS;
  const DAY = 86400000, OLD = 30;
  const need = (value, what) => { if (value === undefined) throw new Error(`current/facts.js has no ${what}`); return value; };
  const modelOf = (role) => need(facts.models[need(facts.roles[role], `role ${role}`)], `model ${facts.roles[role]}`);
  const dateText = (iso) => new Date(`${iso}T12:00`).toLocaleDateString("en-GB", { day: "numeric", month: "long", year: "numeric" });
  const now = (path) => {
    const [first, ...rest] = path.split(".");
    const value = need(rest.reduce((x, key) => x?.[key], facts.roles[first] ? modelOf(first) : facts[first]), path);
    return first === "checked" ? dateText(value) : first === "prices" ? value.toFixed(2) : String(value);
  };

  const table = (head, rows) => {
    const cell = (tag) => (text, i) => `<${tag}${head[i].startsWith("#") ? ' class="n"' : ""}>${tag === "th" ? text.replace("#", "") : text}</${tag}>`;
    return `<div class="table"><table><thead><tr>${head.map(cell("th")).join("")}</tr></thead><tbody>${rows.map((row) => `<tr>${row.map(cell("td")).join("")}</tr>`).join("")}</tbody></table></div>`;
  };
  const link = ({ link: to, name }) => `<a href="${to}">${name}</a>`;
  const version = (x) => x.version + (x.yours ? ` (you have ${x.yours})` : "");
  const speed = (m) => m.speed ?? (m.measured ? Object.entries(m.measured).map(([bits, value]) => `${Math.round(value)} (${bits})`).join(", ") : "not tested");
  const views = {
    today: () => table(["Question", "Answer", "Why"], facts.today.map((x) => {
      const m = x.role && modelOf(x.role);
      return [x.question, m ? `<strong>${m.name}</strong>${m.file ? ` (you have it: <code>${m.file}</code>)` : ""}` : x.answer, x.why];
    })),
    models: () => table(["Model", "Type", "#4-bit file", `#${facts.scoreName}`, "#Your Mac, tokens/s", "Licence", "Use it for"], Object.values(facts.models).filter((m) => !m.old).map((m) =>
      [`${link(m)}<br><span class="small">${m.about}${m.file ? ", on your disk" : ""}</span>`, ...["type", "size", "score"].map((key) => need(m[key], `${key} for ${m.name}`)), speed(m), need(m.licence, `licence for ${m.name}`), need(m.use, `use for ${m.name}`)])),
    otherModels: () => table(["Job", "Pick", "Evidence"], facts.otherModels.map((x) => [x.job, x.pick, x.evidence])),
    runtimes: () => table(["Runtime", "Version", "Choose it when", "Know this"], facts.runtimes.map((x) => [link(x), version(x), x.when, x.know])),
    harnesses: () => `${table(["Harness", "Version", "#Tokens before you type", "Know this"], facts.harnesses.map((x) => [link(x), version(x), x.tokens, x.know]))}`,
    harnessEvidence: () => facts.harnessEvidence,
    tooBig: () => facts.tooBig,
    history: () => table(["Date", "What changed", "Why"], facts.history.map((x) => [x.date, x.change, x.why])),
  };

  document.addEventListener("DOMContentLoaded", () => {
    Object.keys(facts.roles).forEach(modelOf);
    document.querySelectorAll("[data-facts]").forEach((node) => { node.innerHTML = need(views[node.dataset.facts], `view ${node.dataset.facts}`)(); });
    document.querySelectorAll("[data-now]").forEach((node) => { node.textContent = now(node.dataset.now); });
    document.querySelectorAll("[data-checked]").forEach((node) => {
      const date = need(facts.checked[node.dataset.checked], `date for ${node.dataset.checked}`);
      const days = Math.floor((Date.now() - new Date(date)) / DAY);
      node.textContent = `Checked on ${dateText(date)}${days > OLD ? `, ${days} days ago. This is old: ask your teacher “refresh the current facts” before you decide anything.` : "."}`;
      node.classList.toggle("stale", days > OLD);
    });

    // The lessons keep their measurements. When another model has the job now, the page says so.
    const measured = need(facts.models[facts.measuredWith.model], `model ${facts.measuredWith.model}`), current = modelOf("fast");
    const lead = document.body.dataset.lesson && document.querySelector(".lead");
    if (lead && current !== measured && document.querySelector("main").textContent.includes(measured.name.split("-")[0])) {
      const note = document.createElement("div");
      note.className = "note newer-model";
      note.innerHTML = `<p><strong>A newer model has this job now: ${current.name}.</strong> The results in this lesson were measured with ${measured.name} and ${facts.measuredWith.runtime} in ${facts.measuredWith.when}. The idea and the method stay the same, but your numbers will differ. Commands that work with any good model already use the new name. <a href="../reference/current-picks.html">Current picks</a> says why it changed.</p>`;
      lead.after(note);
    }
  });
})();
