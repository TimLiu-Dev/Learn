// Lesson 11: the learner is the tool. The model asks, the learner writes the results.
// Mount: <section class="sim tool-live">. Needs live-model.js.
document.addEventListener("DOMContentLoaded", () => {
  const section = document.querySelector(".tool-live");
  if (!section) return;
  const { el } = window.courseTools;
  const tools = [
    { name: "get_weather", description: "Current weather in a city.", properties: { city: { type: "string" } }, required: ["city"] },
    { name: "convert_currency", description: "Convert an amount of money with today's rate.", properties: { amount: { type: "number" }, source: { type: "string", description: "for example USD" }, target: { type: "string", description: "for example EUR" } }, required: ["amount", "source", "target"] },
  ].map(({ name, description, ...rest }) => ({ type: "function", function: { name, description, parameters: { type: "object", ...rest } } }));
  const EXAMPLES = { get_weather: '{"temp_c": 31, "sky": "rain"}', convert_currency: "Error: the rate service is down" };

  const question = el("textarea", { className: "prompt", value: "How is the weather in Hanoi and in Oslo? And how much is 20 USD in EUR?", ariaLabel: "Question" });
  section.append(el("label", { className: "small" }, "Question", question));
  const live = window.liveModel.panel(section);
  live.run.textContent = "Ask";
  const log = el("div", { ariaLive: "polite" });
  const send = el("button", { type: "button", className: "main", textContent: "Send the results", hidden: true });
  section.append(log, el("div", { className: "buttons" }, send));
  let messages = [], open = [];

  const step = async () => {
    live.say("The model is working.");
    const reply = await live.ask({ messages, tools, max_tokens: 2000 });
    if (reply.thinking) log.append(el("p", { className: "small", textContent: `Thinking: ${reply.thinking.trim()}` }));
    if (reply.text) log.append(el("div", { className: "answer", textContent: reply.text }));
    const calls = reply.tools.map((call, i) => ({ id: `call_${messages.length}_${i}`, type: "function", function: call }));
    messages.push({ role: "assistant", content: reply.text, reasoning_content: reply.thinking, ...(calls.length ? { tool_calls: calls } : {}) });
    open = calls.map((call) => {
      const result = el("textarea", { className: "prompt", value: EXAMPLES[call.function.name] ?? "Error: there is no such tool", ariaLabel: `Result of ${call.function.name}` });
      log.append(el("p", {}, "The model asks: ", el("code", { textContent: `${call.function.name}(${call.function.arguments})` })), el("label", { className: "small" }, "Your result", result));
      return { call, result };
    });
    send.hidden = !open.length;
    live.say(open.length ? `Finish reason: ${reply.finish}. Nothing has run. Change the results if you like, then send them.` : `Finish reason: ${reply.finish}. The exchange is over. It had ${messages.length} messages.`);
  };
  live.onRun(async () => {
    log.replaceChildren();
    messages = [{ role: "user", content: question.value }];
    await step();
  });
  send.addEventListener("click", async () => {
    send.disabled = true;
    messages.push(...open.map(({ call, result }) => ({ role: "tool", tool_call_id: call.id, content: result.value })));
    open.forEach(({ result }) => { result.disabled = true; });
    try { await step(); } catch (error) { live.say(`The request failed: ${error.message}`); } finally { send.disabled = false; }
  });
});
