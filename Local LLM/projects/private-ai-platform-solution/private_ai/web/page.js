// The page. Texts of models and documents go only into textContent, never into HTML (Lesson 39).
import { readEvents } from "./events.js";

const find = (selector) => document.querySelector(selector);
const history = []; // of the chat. The server stores no chats
let key = sessionStorage.getItem("key") ?? ""; // gone when the tab is closed
let request = null;

function element(tag, text, className = "", children = []) {
  const node = document.createElement(tag);
  node.textContent = text;
  node.className = className;
  node.append(...children);
  return node;
}

/** The answer of the platform, or an Error with a sentence for the person. */
async function call(path, { body, headers, signal } = {}) {
  const response = await fetch(path, {
    method: body ? "POST" : "GET", signal, body: body && JSON.stringify(body),
    headers: { Authorization: `Bearer ${key}`, "Content-Type": "application/json", ...headers },
  });
  if (response.ok) return response;
  const data = await response.json().catch(() => ({}));
  throw new Error(data.error?.message ?? `The platform answered with ${response.status}.`);
}

const actions = {
  async chat(text, signal) {
    history.push({ role: "user", content: text });
    const line = find("#items").appendChild(element("p", ""));
    const response = await call("/v1/chat/completions", { signal, body: { model: "main", stream: true, messages: history } });
    let answer = "";
    try {
      for await (const data of readEvents(response.body)) {
        if (data === "[DONE]") return;
        const event = JSON.parse(data);
        if (event.error) throw new Error(event.error.message);
        answer += event.choices?.[0]?.delta?.content ?? "";
        line.textContent = answer || "The model thinks ...";
      }
      throw new Error("The answer is not complete.");
    } finally {
      history.push({ role: "assistant", content: answer });
    }
  },

  async documents(text, signal) {
    const reply = await (await call("/api/ask", { signal, body: { question: text } })).json();
    const sources = reply.sources.map((s) => element("div", `${s.id}: “${s.quote}”`, "source"));
    if (reply.problems.length) sources.push(element("div", `Check this answer before you use it: ${reply.problems.join(". ")}`, "warning"));
    find("#items").append(element("p", reply.answer, "", sources));
  },

  async team(text) {
    const body = { question: text, publish: find("#publish").checked };
    const headers = { "Idempotency-Key": crypto.randomUUID() }; // the same for all tries, so there is only one job
    for (let tries = 1; ; tries++) {
      try {
        await call("/api/jobs", { body, headers });
        break;
      } catch (error) {
        if (!(error instanceof TypeError) || tries === 3) throw error; // TypeError: the network failed, and nobody knows if the job exists
        await new Promise((resolve) => setTimeout(resolve, 1000 * tries));
      }
    }
    await showJobs();
  },
};

function showJob(job) {
  const parts = [element("strong", `${job.status}: `), job.question];
  if (job.status === "running") parts.push(element("div", `finished steps: ${job.steps.join(", ") || "none"}`));
  if (job.result?.error) parts.push(element("div", job.result.error, "warning"));
  if (job.result?.report) parts.push(element("details", "", "", [element("summary", "Report"), element("pre", job.result.report)]));
  if (job.status === "waiting") {
    const wish = element("input", "");
    wish.placeholder = "or write what to change";
    const send = async (answer) => {
      if (answer) await call(`/api/jobs/${job.id}/answer`, { body: { answer, digest: job.digest } }).catch((error) => { find("#error").textContent = error.message; });
      await showJobs();
    };
    const buttons = [["Publish this text", () => "yes"], ["No", () => "no"], ["Change it", () => wish.value.trim()]].map(([label, answer]) => {
      const button = element("button", label);
      button.addEventListener("click", () => send(answer()));
      return button;
    });
    const { path, text } = job.result;
    parts.push(element("p", `May the platform write this text to ${path}?${job.result["replaces an old file"] ? " It replaces an old file." : ""}`), element("pre", text), ...buttons, wish);
  }
  return element("div", "", `job ${job.status}`, parts);
}

let shown = "";
async function showJobs() {
  const jobs = await (await call("/api/jobs")).json();
  if (JSON.stringify(jobs) === shown) return; // do not disturb a person who writes a wish
  shown = JSON.stringify(jobs);
  find("#jobs").replaceChildren(...jobs.map(showJob));
}

async function signIn() {
  const me = await (await call("/api/me")).json();
  sessionStorage.setItem("key", key);
  find("#who").textContent = `${me.user}, ${me.documents.length} documents`;
  find("#login").hidden = true;
  find("#app").hidden = false;
  await showJobs();
  setInterval(() => showJobs().catch(() => {}), 3000);
}

find("#login").addEventListener("submit", (event) => {
  event.preventDefault();
  key = find("#key").value.trim();
  signIn().catch((error) => { find("#key").value = ""; find("#key").placeholder = error.message; });
});

find("#ask").addEventListener("change", (event) => {
  if (event.target.name === "mode") find("#publish-box").hidden = event.target.value !== "team";
});

find("#ask").addEventListener("submit", async (event) => {
  event.preventDefault();
  const text = find("#text").value.trim(), mode = new FormData(event.target).get("mode");
  if (!text || request) return;
  const mine = (request = new AbortController());
  find("#text").value = find("#error").textContent = "";
  find("#items").append(element("p", text, "user"));
  find("#send").hidden = !(find("#stop").hidden = false);
  try {
    await actions[mode](text, mine.signal);
  } catch (error) {
    if (!mine.signal.aborted) find("#error").textContent = error instanceof TypeError ? "The platform does not answer. Is it running?" : error.message;
  }
  request = null;
  find("#send").hidden = !(find("#stop").hidden = true);
});

find("#stop").addEventListener("click", () => request?.abort());

if (key) signIn().catch(() => sessionStorage.removeItem("key"));
