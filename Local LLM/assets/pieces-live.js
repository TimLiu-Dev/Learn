// Live lab: the raw pieces of a streamed answer, and a button that really stops it.   <section class="pieces-live"><h2/><p/></section>
document.addEventListener("DOMContentLoaded", () => {
  const { el } = window.courseTools;
  document.querySelectorAll(".pieces-live").forEach((section) => {
    section.classList.add("live");
    const guess = el("input", { type: "text", placeholder: "one short sentence" });
    const live = window.liveModel.panel(section, [el("label", {}, "Your prediction: what is in one piece?", guess)]);
    const stop = el("button", { type: "button", textContent: "Stop", disabled: true });
    live.run.after(stop);
    const output = el("pre", { className: "output", textContent: "Raw text from the server appears here." });
    section.append(output);
    let request;
    stop.addEventListener("click", () => request?.abort());
    live.onRun(async () => {
      if (!guess.value.trim()) { live.say("Write your prediction first."); guess.focus(); return; }
      request = new AbortController();
      stop.disabled = false;
      output.textContent = "";
      live.say("Asking for a long story.");
      let count = 0, open = 0, last = "";
      const start = performance.now();
      try {
        const response = await fetch(live.url("/chat/completions"), { method: "POST", headers: live.headers(), signal: request.signal, body: JSON.stringify({
          model: live.model.value, stream: true, max_tokens: 1500, chat_template_kwargs: { enable_thinking: false },
          messages: [{ role: "user", content: "Tell me a long story about a printer. Use many emojis." }] }) });
        if (!response.ok) throw new Error(`the server said ${response.status}`);
        const reader = response.body.getReader(), decoder = new TextDecoder();
        for (let part; !(part = await reader.read()).done;) {
          const text = decoder.decode(part.value, { stream: true });
          count += 1;
          last = (last + text).slice(-4);
          if (!/\n\r?\n$/.test(last)) open += 1;
          if (count <= 6) output.textContent += `piece ${count}, ${part.value.length} bytes, after ${((performance.now() - start) / 1000).toFixed(2)} s\n${JSON.stringify(text).slice(0, 420)}\n\n`;
          live.say(`${count} pieces. ${open} of them ended in the middle of an event.`);
        }
        live.say(`Complete: ${count} pieces. ${open} of them ended in the middle of an event. Your prediction was: “${guess.value.trim()}”.`);
      } catch (error) {
        if (error.name !== "AbortError") throw error;
        live.say(`Stopped after ${count} pieces and ${((performance.now() - start) / 1000).toFixed(1)} s. ${open} pieces ended in the middle of an event. Your prediction was: “${guess.value.trim()}”.`);
      } finally { stop.disabled = true; }
    });
  });
});
