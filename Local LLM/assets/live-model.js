// Live labs talk to the learner's own model server.
//
// 1. Speed:  <section class="live" id="live-speed"><h2/><p/></section>
// 2. Chat:   <section class="live-chat" id="live-x"><h2/><p/>
//              <script type="application/json">{"predict": "question", "prompt": "text", "variants": [{"label": "A", "body": {...}}]}</script></section>
//    Every variant is one request. `body` is merged into the request (temperature, tools, response_format, messages ...).
//    The learner can edit the prompt, unless a variant has its own `messages`.
// 3. Own lab: const panel = window.liveModel.panel(section); await panel.ask(body, onText)
(() => {
  const KEY = "local-llm-server";
  const load = () => { try { return JSON.parse(localStorage.getItem(KEY)) || {}; } catch { return {}; } };
  const store = (value) => { try { localStorage.setItem(KEY, JSON.stringify({ ...load(), ...value })); } catch { /* private window */ } };

  // Address, key, model list and messages. Returns what a lab needs to send requests.
  const panel = (section, extra = []) => {
    const { el } = window.courseTools;
    const base = el("input", { value: load().base ?? "http://localhost:8000/v1", spellcheck: false });
    const key = el("input", { type: "password", autocomplete: "off", placeholder: "empty if your server needs none" }); // never saved
    const model = el("select", { disabled: true }, el("option", { textContent: "Connect first" }));
    const connect = el("button", { type: "button", textContent: "Connect" });
    const run = el("button", { type: "button", className: "main", textContent: "Run", disabled: true });
    const message = el("p", { className: "small", ariaLive: "polite", textContent: "Start your server (omlx start), then connect. Nothing leaves your own network." });
    const url = (path) => `${base.value.trim().replace(/\/$/, "")}${path}`;
    const headers = () => ({ "Content-Type": "application/json", ...(key.value ? { Authorization: `Bearer ${key.value}` } : {}) });
    const say = (text) => { message.textContent = text; };
    const failed = (error) => say(location.protocol === "https:"
      ? "This page came from the internet, so the browser blocks your local server. Open the lesson file from your disk."
      : `No answer (${error.message}). Check: the server runs (omlx start), the address is right, the key is right, and Chrome may use your local network if it asks. You can do the rest of the lesson without a server.`);
    const request = async (path, options) => {
      const response = await fetch(url(path), { headers: headers(), ...options });
      if (!response.ok) throw new Error(`the server said ${response.status}: ${(await response.text()).slice(0, 300)}`);
      return response;
    };
    const post = async (path, body) => (await request(path, { method: "POST", body: JSON.stringify({ model: model.value, ...body }) })).json();

    connect.addEventListener("click", async () => {
      say("Connecting ...");
      try {
        const { data } = await (await request("/models")).json();
        model.replaceChildren(...data.map(({ id }) => el("option", { value: id, textContent: id, selected: id === load().model })));
        model.disabled = run.disabled = data.length === 0;
        store({ base: base.value });
        say(data.length ? `Connected. ${data.length} models found.` : "Connected, but the server has no models.");
      } catch (error) { failed(error); }
    });
    model.addEventListener("change", () => store({ model: model.value }));

    // One streamed chat request. onText(text, isThinking) is called for every piece.
    const ask = async (body, onText) => {
      const start = performance.now();
      let first, last, usage, finish, text = "", thinking = "";
      const tools = [];
      const response = await request("/chat/completions", { method: "POST", body: JSON.stringify({ model: model.value, stream: true, stream_options: { include_usage: true }, ...body }) });
      const reader = response.body.pipeThrough(new TextDecoderStream()).getReader();
      for (let rest = "", part; !(part = await reader.read()).done;) {
        const lines = (rest + part.value).split("\n");
        rest = lines.pop();
        for (const line of lines) {
          if (!line.startsWith("data: ") || line.includes("[DONE]")) continue;
          const event = JSON.parse(line.slice(6));
          if (event.error) throw new Error(event.error.message ?? JSON.stringify(event.error));
          usage = event.usage ?? usage;
          const choice = event.choices?.[0];
          finish = choice?.finish_reason ?? finish;
          const delta = choice?.delta ?? {};
          const thought = delta.reasoning_content || delta.reasoning;
          if (thought || delta.content || delta.tool_calls) { last = performance.now(); first ??= last; }
          if (thought) { thinking += thought; onText?.(thought, true); }
          if (delta.content) { text += delta.content; onText?.(delta.content, false); }
          for (const call of delta.tool_calls ?? []) {
            const tool = (tools[call.index ?? 0] ??= { name: "", arguments: "" });
            tool.name += call.function?.name ?? ""; tool.arguments += call.function?.arguments ?? "";
          }
        }
      }
      if (first === undefined) throw new Error("the server sent no text");
      const tokens = usage?.completion_tokens;
      return { text, thinking, tools, finish, usage, tokens, wait: (first - start) / 1000, seconds: (performance.now() - start) / 1000, speed: tokens > 1 && last > first ? ((tokens - 1) * 1000) / (last - first) : undefined };
    };
    section.append(el("div", { className: "fields" }, el("label", {}, "Server address", base), el("label", {}, "API key (not saved)", key), el("label", {}, "Model", model), ...extra),
      el("div", { className: "buttons" }, connect, run), message);
    // Runs a function with the buttons locked, and shows errors.
    const onRun = (action) => run.addEventListener("click", async () => {
      run.disabled = connect.disabled = true;
      try { await action(); } catch (error) { failed(error); } finally { run.disabled = connect.disabled = false; }
    });
    return { ask, post, say, onRun, run, model, url, headers };
  };
  window.liveModel = { panel };

  const speedLab = (section) => {
    const { el } = window.courseTools;
    const guess = el("input", { type: "number", min: 1, step: "any", placeholder: "for example 20" });
    const live = panel(section, [el("label", {}, "Your prediction, tokens per second", guess)]);
    const answer = el("div", { className: "answer", hidden: true });
    const readout = el("div", { className: "readout" });
    live.run.textContent = "Measure";
    section.append(readout, answer);
    live.onRun(async () => {
      const predicted = Number(guess.value);
      if (!(predicted > 0)) { live.say("Write your prediction first. A guess that you can check teaches more than a number that you only read."); guess.focus(); return; }
      readout.replaceChildren(); answer.hidden = false; answer.textContent = "";
      const body = (tokens) => ({ max_tokens: tokens, messages: [{ role: "user", content: `Request ${crypto.randomUUID()}. Explain in plain words how a lighthouse works.` }] });
      live.say("Loading and warming up the model. A big model can need 20 seconds or more.");
      await live.ask(body(64));
      live.say("Measuring. The text below is the model thinking and answering.");
      const { wait, speed, tokens } = await live.ask(body(200), (text) => { answer.append(text); answer.scrollTop = answer.scrollHeight; });
      if (!speed) throw new Error("the server sent no token counts");
      const box = (value, label) => el("div", {}, el("b", { textContent: value }), label);
      const off = Math.round((speed / predicted - 1) * 100);
      readout.replaceChildren(box(`${predicted}`, "your prediction, tokens/s"), box(speed.toFixed(1), `measured, tokens/s (${tokens} tokens)`), box(`${off > 0 ? "+" : ""}${off}%`, "measured against prediction"), box(`${wait.toFixed(2)} s`, "wait for the first token"));
      live.say(off > 25 ? "Much faster than your prediction. Is this a mixture-of-experts model, or is speculative decoding on? Both make a model faster than the simple rule."
        : off < -25 ? "Much slower than your prediction. Is another program using the GPU, is the Mac on battery, or is this a dense model?"
        : "Within 25% of your prediction. That is good enough to decide about a download.");
    });
  };

  const chatLab = (section) => {
    const { el } = window.courseTools;
    const setup = JSON.parse(section.querySelector("script[type='application/json']").textContent);
    const prompt = el("textarea", { className: "prompt", value: setup.prompt ?? "", ariaLabel: "Prompt" });
    const guess = el("input", { type: "text", placeholder: "one short sentence" });
    if (setup.prompt) section.append(el("label", { className: "small" }, "Prompt (you can change it)", prompt));
    const live = panel(section, setup.predict ? [el("label", {}, setup.predict, guess)] : []);
    const results = el("div");
    section.append(results);
    live.onRun(async () => {
      if (setup.predict && !guess.value.trim()) { live.say("Write your prediction first."); guess.focus(); return; }
      results.replaceChildren();
      for (const variant of setup.variants) {
        const body = { max_tokens: 400, messages: [{ role: "user", content: prompt.value }], ...variant.body };
        const thinking = el("div", { className: "small answer", hidden: true });
        const answer = el("div", { className: "answer" });
        const facts = el("p", { className: "small" });
        results.append(el("h3", { textContent: variant.label }), thinking, answer, facts, el("details", {}, el("summary", { className: "small", textContent: "The request" }), el("pre", {}, el("code", { textContent: JSON.stringify(body, null, 2) }))));
        live.say(`Running: ${variant.label}. The first request also loads the model.`);
        const r = await live.ask(body, (text, isThinking) => { const box = isThinking ? thinking : answer; box.hidden = false; box.append(text); box.scrollTop = box.scrollHeight; });
        for (const tool of r.tools) answer.append(`${answer.textContent ? "\n" : ""}The model asks for a tool: ${tool.name}(${tool.arguments})`);
        if (!answer.textContent) answer.textContent = "(no answer text)";
        facts.textContent = `Stopped because: ${r.finish}. ${r.usage ? `${r.usage.prompt_tokens} tokens read, ${r.tokens} written. ` : ""}First token after ${r.wait.toFixed(2)} s, finished after ${r.seconds.toFixed(1)} s.${r.thinking ? " The small box is the thinking." : ""}`;
      }
      live.say(setup.predict ? `Finished. Your prediction was: “${guess.value.trim()}”. Were you right?` : "Finished.");
    });
  };

  document.addEventListener("DOMContentLoaded", () => {
    document.querySelectorAll(".live").forEach(speedLab);
    document.querySelectorAll(".live-chat").forEach(chatLab);
  });
})();
