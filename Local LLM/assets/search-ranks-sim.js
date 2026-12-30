// Lesson 24: the place of the first right chunk for 24 questions, measured on 29 December 2026.   <section class="sim search-ranks-sim">
// [kind, question, words, vectors, hybrid, hybrid + reranker]. null: not among the first 20.
document.addEventListener("DOMContentLoaded", () => {
  const rows = [["word", "What does CVE-2026-102697 allow?", 1, 1, 1, 1],
    ["word", "How many bits per weight does Q5_K_M use?", 1, 2, 1, 1],
    ["word", "What is the default value of --max-concurrent-requests in oMLX?", 1, 1, 1, 1],
    ["word", "Which port does flm serve use?", 1, 7, 2, 1],
    ["word", "What is arXiv 2609.19169 about?", 1, null, 5, 1],
    ["word", "Which values does --fine-tune-type accept in mlx-lm?", 1, 1, 1, 1],
    ["word", "What licence does Crush have?", 2, 1, 1, 1],
    ["word", "What does an oQ name ending in -ngram mean?", 1, 1, 1, 1],
    ["word", "Which wire_api value does Codex CLI accept?", 2, 2, 2, 1],
    ["word", "What is the TTM/GTT advice for ROCm 10.0 on Linux?", 1, 1, 1, 1],
    ["meaning", "How many computers with an unprotected Ollama were found on the internet?", 9, 1, 3, 1],
    ["meaning", "My laptop joins the network of a coffee shop. When can people there reach my model server?", 1, 1, 1, 1],
    ["meaning", "May I earn money with the voice model from Fish Audio?", 1, 1, 1, 1],
    ["meaning", "Which tiny voice model is better than Kokoro in the arena?", 1, 1, 1, 1],
    ["meaning", "Why can a judge that approves everything still look good?", 2, 1, 1, 2],
    ["meaning", "A model got 80 percent on 50 questions. How sure is that?", 1, 1, 1, 1],
    ["meaning", "Does it help to shorten old tool results when the window is small?", 1, 1, 1, 1],
    ["meaning", "By how much did a lead model with helpers beat a single one at Anthropic?", 1, 1, 1, 1],
    ["meaning", "Who is buying Hugging Face?", 1, 1, 1, 1],
    ["meaning", "What do employers think of people who have only used Ollama?", 1, 1, 1, 1],
    ["meaning", "How much memory does Qwen3-8B need to remember a conversation of 32,768 tokens?", 2, 2, 1, 1],
    ["meaning", "Which Microsoft library for agents is no longer maintained?", 4, 1, 3, 1],
    ["meaning", "How do I stop a web page in my browser from using my local model?", 1, 1, 1, 1],
    ["meaning", "How many more documents are found if every piece gets a short explanation of its context?", 3, 1, 1, 3]];
  const names = ["Words", "Vectors", "Hybrid", "Reranked"];
  const { el } = window.courseTools;
  document.querySelectorAll(".search-ranks-sim").forEach((section) => {
    const k = el("input", { type: "range", min: 1, max: 10, value: 3 });
    const label = el("span"), totals = el("div", { className: "readout", ariaLive: "polite" }), body = el("tbody");
    const draw = () => {
      const limit = Number(k.value), found = (place) => place !== null && place <= limit;
      label.textContent = `The model may read the first ${limit} ${limit === 1 ? "result" : "results"}`;
      totals.replaceChildren(...names.map((name, i) => el("div", {}, el("b", { textContent: `${rows.filter((row) => found(row[i + 2])).length} of ${rows.length}` }), name)));
      body.replaceChildren(...rows.map((row) => el("tr", {}, el("td", { textContent: row[1] }), ...names.map((_, i) => {
        const place = row[i + 2];
        return el("td", { className: `n ${found(place) ? "pass" : "fail"}`, textContent: `${place ?? "–"}${found(place) ? "" : " ✗"}` });
      }))));
    };
    k.addEventListener("input", draw);
    section.append(el("div", { className: "fields" }, el("label", {}, label, k)), totals,
      el("div", { className: "table" }, el("table", {}, el("thead", {}, el("tr", {}, el("th", { textContent: "Question" }), ...names.map((name) => el("th", { className: "n", textContent: name })))), body)));
    draw();
  });
});
